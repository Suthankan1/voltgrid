package com.voltgrid.station.application;

import com.voltgrid.station.domain.CommandStatus;
import com.voltgrid.station.domain.StationStatus;
import com.voltgrid.station.infrastructure.persistence.jpa.StationCommandDispatchEntity;
import com.voltgrid.station.infrastructure.persistence.jpa.StationCommandDispatchRepository;
import com.voltgrid.station.infrastructure.persistence.jpa.StationCommandEntity;
import com.voltgrid.station.infrastructure.persistence.jpa.StationCommandJpaRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.json.JsonMapper;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

/**
 * Recovers committed OCPP commands that were not dispatched. Sends outside the database lock.
 * A claimed row can be sent again after the claim lease expires, so delivery is at-least-once
 * and uses the original message id. A timeout or exhausted attempt is recorded as uncertain,
 * not as a charger rejection.
 */
@Service
public class StationCommandDispatchRelay {

    static final int MAX_ATTEMPTS = 3;
    static final Duration CLAIM_LEASE = Duration.ofSeconds(30);

    private static final Logger log = LoggerFactory.getLogger(StationCommandDispatchRelay.class);
    private static final String UNCERTAIN_DELIVERY_RESPONSE =
            "{\"status\":\"Uncertain\",\"reason\":\"Station disconnected or send outcome was ambiguous\"}";
    private static final String EXPIRED_BEFORE_SEND_RESPONSE =
            "{\"status\":\"Uncertain\",\"reason\":\"Command expired before transmission\"}";

    private final StationCommandDispatchRepository dispatchRepository;
    private final StationCommandJpaRepository commandRepository;
    private final StationReader stationReader;
    private final CommandDispatchSealer sealer;
    private final JsonMapper jsonMapper;
    private final TransactionTemplate claimTransaction;
    private final TransactionTemplate resultTransaction;
    private final AuthorizationClient authorizationClient;
    private final boolean requireAuthorizationForRemoteStart;
    private volatile OcppCommandSender commandSender;

    public StationCommandDispatchRelay(
            StationCommandDispatchRepository dispatchRepository,
            StationCommandJpaRepository commandRepository,
            StationReader stationReader,
            CommandDispatchSealer sealer,
            JsonMapper jsonMapper,
            PlatformTransactionManager transactionManager,
            @Autowired(required = false) AuthorizationClient authorizationClient,
            @Value("${voltgrid.authorization.required-for-remote-start:true}") boolean requireAuthorizationForRemoteStart
    ) {
        this.dispatchRepository = dispatchRepository;
        this.commandRepository = commandRepository;
        this.stationReader = stationReader;
        this.sealer = sealer;
        this.jsonMapper = jsonMapper;
        this.authorizationClient = authorizationClient;
        this.requireAuthorizationForRemoteStart = requireAuthorizationForRemoteStart;
        this.claimTransaction = new TransactionTemplate(transactionManager);
        this.resultTransaction = new TransactionTemplate(transactionManager);
        this.resultTransaction.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    }

    @Autowired(required = false)
    public void setCommandSender(@org.springframework.context.annotation.Lazy OcppCommandSender commandSender) {
        this.commandSender = commandSender;
    }

    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    public StationCommandEntity dispatch(UUID commandId) {
        String owner = UUID.randomUUID().toString();
        Claimed claimed = claimTransaction.execute(status -> claim(dispatchRepository.lockByCommandId(commandId), owner));
        if (claimed == null) {
            return commandRepository.findById(commandId).orElseThrow();
        }
        return finish(claimed);
    }

    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    public boolean recoverNext() {
        return recoverNext(true);
    }

    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    public boolean recoverNextScheduled() {
        return recoverNext(false);
    }

    private boolean recoverNext(boolean includeDeferred) {
        String owner = UUID.randomUUID().toString();
        Claimed claimed = claimTransaction.execute(status -> claim(dispatchRepository.lockNextRecoverable(includeDeferred), owner));
        if (claimed == null) {
            return false;
        }
        finish(claimed);
        return true;
    }

    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    public int recoverForStation(String stationId) {
        if (stationId == null || stationId.isBlank()) {
            return 0;
        }
        int recovered = 0;
        for (int attempt = 0; attempt < 25; attempt++) {
            String owner = UUID.randomUUID().toString();
            Claimed claimed = claimTransaction.execute(status ->
                    claim(dispatchRepository.lockNextRecoverableForStation(stationId), owner));
            if (claimed == null) {
                return recovered;
            }
            finish(claimed);
            recovered++;
        }
        return recovered;
    }

    private Claimed claim(Optional<StationCommandDispatchEntity> locked, String owner) {
        if (locked.isEmpty()) {
            return null;
        }
        StationCommandDispatchEntity row = locked.get();
        if (row.getPublishedAt() != null || row.getAttempts() >= MAX_ATTEMPTS) {
            return null;
        }
        if (row.getClaimOwner() != null && row.getClaimedAt() != null
                && row.getClaimedAt().isAfter(Instant.now().minus(CLAIM_LEASE))) {
            return null;
        }
        StationCommandEntity command = commandRepository.findById(row.getCommandId()).orElse(null);
        if (command == null) {
            return null;
        }
        if (command.getStatus() != CommandStatus.REQUESTED) {
            abandon(row, null);
            return null;
        }
        String wire;
        try {
            wire = sealer.open(row.getSealedPayload());
        } catch (RuntimeException exception) {
            log.warn("Command {} has an unreadable dispatch seal and will not be sent", row.getCommandId());
            abandon(row, "seal_invalid");
            command.setStatus(CommandStatus.UNCERTAIN);
            command.setResponsePayload("{\"status\":\"Uncertain\",\"reason\":\"Dispatch seal is unreadable\"}");
            commandRepository.save(command);
            return null;
        }
        row.setClaimOwner(owner);
        row.setClaimedAt(Instant.now());
        dispatchRepository.saveAndFlush(row);
        return new Claimed(command.getId(), owner, wire, command.getStationId(), command.getMessageId(), command.getAction());
    }

    private StationCommandEntity finish(Claimed claimed) {
        try {
            AuthDecision decision = authorize(claimed);
            if (decision.gate() == AuthorizationGate.UNAVAILABLE) {
                recordRetry(claimed, "authorization_unavailable");
                return reload(claimed.commandId());
            }
            if (decision.gate() == AuthorizationGate.REJECTED) {
                complete(claimed, CommandStatus.REJECTED,
                        "{\"status\":\"Rejected\",\"reason\":\"" + decision.reason() + "\"}");
                return reload(claimed.commandId());
            }

            // Authorization and claim work can race with timeout and concurrent recovery.
            // Re-check ownership, status and expiry immediately before touching the socket.
            SendGate gate = verifyBeforeSend(claimed);
            if (gate == SendGate.STALE_CLAIM) {
                log.info("Skipping transmission for command {} because the dispatch claim is no longer current",
                        claimed.commandId());
                return reload(claimed.commandId());
            }
            if (gate == SendGate.EXPIRED) {
                complete(claimed, CommandStatus.UNCERTAIN, EXPIRED_BEFORE_SEND_RESPONSE);
                return reload(claimed.commandId());
            }
            if (gate == SendGate.NOT_REQUESTED) {
                claimTransaction.executeWithoutResult(transaction -> dispatchRepository.lockByCommandId(claimed.commandId())
                        .filter(row -> claimed.owner().equals(row.getClaimOwner()))
                        .ifPresent(row -> abandon(row, "command_state_changed")));
                return reload(claimed.commandId());
            }

            boolean sent = commandSender != null && commandSender.sendCall(
                    claimed.stationId(), claimed.messageId(), claimed.action(), claimed.wire());
            if (!sent) {
                // Process-local session maps: another replica may own the live socket.
                // Do not poison the command as UNCERTAIN when fencing says the station is online elsewhere.
                if (shouldDeferToPeerSession(claimed.stationId())) {
                    log.info(
                            "No local OCPP session for command {} on station {}; releasing claim for peer recovery",
                            claimed.commandId(),
                            claimed.stationId()
                    );
                    recordRetry(claimed, "no_local_session");
                    return reload(claimed.commandId());
                }
                // A false send result is not proof the charger rejected the command.
                complete(claimed, CommandStatus.UNCERTAIN, UNCERTAIN_DELIVERY_RESPONSE);
                return reload(claimed.commandId());
            }
            complete(claimed, CommandStatus.PENDING, null);
            return reload(claimed.commandId());
        } catch (RuntimeException exception) {
            log.warn("Command {} was not dispatched and remains recoverable", claimed.commandId());
            recordRetry(claimed, "send_failed");
            return reload(claimed.commandId());
        }
    }

    /**
     * True when this process has no open session but durable fencing shows an active
     * connection generation (ONLINE) — the live socket likely lives on a peer replica.
     */
    private boolean shouldDeferToPeerSession(String stationId) {
        if (commandSender != null && commandSender.isStationConnected(stationId)) {
            // Local session present: a false send is an ambiguous local delivery outcome.
            return false;
        }
        return stationReader.findById(stationId)
                .filter(station -> station.status() == StationStatus.ONLINE)
                .filter(station -> station.connectionGeneration() > 0)
                .isPresent();
    }

    private SendGate verifyBeforeSend(Claimed claimed) {
        SendGate gate = claimTransaction.execute(transaction -> {
            StationCommandDispatchEntity row = dispatchRepository.lockByCommandId(claimed.commandId()).orElse(null);
            if (row == null || row.getPublishedAt() != null || !claimed.owner().equals(row.getClaimOwner())) {
                return SendGate.STALE_CLAIM;
            }
            StationCommandEntity command = commandRepository.findById(claimed.commandId()).orElse(null);
            if (command == null) {
                abandon(row, "missing_command");
                return SendGate.STALE_CLAIM;
            }
            if (command.getStatus() != CommandStatus.REQUESTED) {
                return SendGate.NOT_REQUESTED;
            }
            if (command.getExpiresAt() != null && !command.getExpiresAt().isAfter(Instant.now())) {
                return SendGate.EXPIRED;
            }
            return SendGate.READY;
        });
        return gate != null ? gate : SendGate.STALE_CLAIM;
    }

    private AuthDecision authorize(Claimed claimed) {
        if (!"RequestStartTransaction".equals(claimed.action())) {
            return new AuthDecision(AuthorizationGate.ALLOWED, null);
        }
        // Secure configuration must not fail open when the AuthorizationClient bean is absent.
        if (authorizationClient == null) {
            if (requireAuthorizationForRemoteStart) {
                log.warn(
                        "RequestStartTransaction {} rejected: AuthorizationClient missing while required-for-remote-start",
                        claimed.commandId()
                );
                return new AuthDecision(AuthorizationGate.REJECTED, "AUTHORIZATION_CLIENT_MISSING");
            }
            return new AuthDecision(AuthorizationGate.ALLOWED, null);
        }
        String token = idToken(claimed.wire());
        if (token.isBlank()) {
            return new AuthDecision(AuthorizationGate.REJECTED, "INVALID_TOKEN");
        }
        AuthorizationResult result;
        try {
            result = authorizationClient.authorize(claimed.stationId(), token);
        } catch (RuntimeException exception) {
            log.warn("Authorization check failed closed for command {}", claimed.commandId());
            return new AuthDecision(AuthorizationGate.UNAVAILABLE, null);
        }
        if (result == null || result.outcome() == null) {
            return new AuthDecision(AuthorizationGate.UNAVAILABLE, null);
        }
        if (result.outcome() == AuthorizationOutcome.ACCEPTED) {
            return new AuthDecision(AuthorizationGate.ALLOWED, null);
        }
        if (result.reason() == null || result.reason() == AuthorizationReasonCode.UNSPECIFIED) {
            return new AuthDecision(AuthorizationGate.UNAVAILABLE, null);
        }
        return new AuthDecision(AuthorizationGate.REJECTED, result.reason().name());
    }

    private void complete(Claimed claimed, CommandStatus status, String responsePayload) {
        // Command status and dispatch abandon must commit together. A crash between the
        // previous two transactions left PENDING/REJECTED/UNCERTAIN commands with a still-
        // claimable unpublished row until the lease expired.
        resultTransaction.executeWithoutResult(transaction -> {
            commandRepository.updateDispatchResult(
                    claimed.commandId(), CommandStatus.REQUESTED, status, responsePayload);
            dispatchRepository.lockByCommandId(claimed.commandId())
                    .filter(row -> claimed.owner().equals(row.getClaimOwner()))
                    .ifPresent(row -> abandon(row, null));
        });
    }

    private void recordRetry(Claimed claimed, String errorCode) {
        resultTransaction.executeWithoutResult(transaction -> {
            StationCommandDispatchEntity row = dispatchRepository.lockByCommandId(claimed.commandId()).orElse(null);
            if (row == null || !claimed.owner().equals(row.getClaimOwner()) || row.getPublishedAt() != null) {
                return;
            }
            row.setClaimOwner(null);
            row.setClaimedAt(null);
            row.setAttempts(row.getAttempts() + 1);
            row.setLastError(errorCode);
            dispatchRepository.saveAndFlush(row);
            if (row.getAttempts() >= MAX_ATTEMPTS) {
                abandon(row, errorCode);
                commandRepository.updateDispatchResult(
                        claimed.commandId(),
                        CommandStatus.REQUESTED,
                        CommandStatus.UNCERTAIN,
                        "{\"status\":\"Uncertain\",\"reason\":\"Dispatch attempts exhausted\"}");
            } else {
                dispatchRepository.deferScheduledRetry(row.getCommandId());
            }
        });
    }

    public void abandonUnpublished(UUID commandId, String errorCode) {
        claimTransaction.executeWithoutResult(transaction ->
                dispatchRepository.lockByCommandId(commandId)
                        .filter(row -> row.getPublishedAt() == null)
                        .ifPresent(row -> abandon(row, errorCode)));
    }

    private void abandon(StationCommandDispatchEntity row, String errorCode) {
        row.setPublishedAt(Instant.now());
        row.setSealedPayload("");
        row.setClaimOwner(null);
        row.setClaimedAt(null);
        if (errorCode != null) {
            row.setLastError(errorCode);
        }
        dispatchRepository.saveAndFlush(row);
    }

    private StationCommandEntity reload(UUID commandId) {
        return commandRepository.findById(commandId).orElseThrow();
    }

    private String idToken(String wire) {
        var value = jsonMapper.readTree(wire).path("idToken").path("idToken");
        return value.isString() ? value.stringValue() : "";
    }

    private enum AuthorizationGate {
        ALLOWED,
        REJECTED,
        UNAVAILABLE
    }

    private enum SendGate {
        READY,
        STALE_CLAIM,
        EXPIRED,
        NOT_REQUESTED
    }

    private record AuthDecision(AuthorizationGate gate, String reason) {}

    private record Claimed(
            UUID commandId,
            String owner,
            String wire,
            String stationId,
            String messageId,
            String action
    ) {}
}
