package com.voltgrid.station.application;

import com.voltgrid.station.application.security.TenantAccessDeniedException;
import com.voltgrid.station.domain.CommandStatus;
import com.voltgrid.station.domain.StationCommand;
import com.voltgrid.station.domain.TransactionStatus;
import com.voltgrid.station.infrastructure.persistence.jpa.ChargingStationJpaRepository;
import com.voltgrid.station.infrastructure.persistence.jpa.ChargingTransactionEntity;
import com.voltgrid.station.infrastructure.persistence.jpa.ChargingTransactionJpaRepository;
import com.voltgrid.station.infrastructure.persistence.jpa.DriverSessionOwnershipJpaRepository;
import com.voltgrid.station.infrastructure.persistence.jpa.StationCommandDispatchEntity;
import com.voltgrid.station.infrastructure.persistence.jpa.StationCommandDispatchRepository;
import com.voltgrid.station.infrastructure.persistence.jpa.StationCommandEntity;
import com.voltgrid.station.infrastructure.persistence.jpa.StationCommandJpaRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;

import org.postgresql.util.PSQLException;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

@Service
public class StationCommandService {

    private static final Logger log = LoggerFactory.getLogger(StationCommandService.class);
    private static final Duration DEFAULT_COMMAND_TIMEOUT = Duration.ofSeconds(30);

    private final StationCommandJpaRepository repository;
    private final ChargingStationJpaRepository chargingStationRepository;
    private final ChargingTransactionJpaRepository chargingTransactionRepository;
    private final StationCommandDispatchRepository dispatchRepository;
    private final DriverSessionOwnershipJpaRepository driverOwnership;
    private final CommandDispatchSealer dispatchSealer;
    private final StationCommandDispatchRelay dispatchRelay;
    private final StationRemoteStartIdAllocator remoteStartIdAllocator;
    private final JsonMapper jsonMapper;
    private final TransactionTemplate transactionTemplate;

    @Autowired
    public StationCommandService(
            StationCommandJpaRepository repository,
            @Autowired(required = false) ChargingStationJpaRepository chargingStationRepository,
            @Autowired(required = false) ChargingTransactionJpaRepository chargingTransactionRepository,
            StationCommandDispatchRepository dispatchRepository,
            DriverSessionOwnershipJpaRepository driverOwnership,
            CommandDispatchSealer dispatchSealer,
            StationCommandDispatchRelay dispatchRelay,
            StationRemoteStartIdAllocator remoteStartIdAllocator,
            JsonMapper jsonMapper,
            PlatformTransactionManager transactionManager
    ) {
        this.repository = repository;
        this.chargingStationRepository = chargingStationRepository;
        this.chargingTransactionRepository = chargingTransactionRepository;
        this.dispatchRepository = dispatchRepository;
        this.driverOwnership = driverOwnership;
        this.dispatchSealer = dispatchSealer;
        this.dispatchRelay = dispatchRelay;
        this.remoteStartIdAllocator = remoteStartIdAllocator;
        this.jsonMapper = jsonMapper;
        this.transactionTemplate = new TransactionTemplate(transactionManager);
    }

    @Autowired(required = false)
    public void setCommandSender(@org.springframework.context.annotation.Lazy OcppCommandSender commandSender) {
        dispatchRelay.setCommandSender(commandSender);
    }

    public StationCommand requestStartTransaction(
            String stationId,
            int evseId,
            String idToken,
            String remoteStartId,
            String idempotencyKey
    ) {
        return requestStartTransaction(stationId, evseId, idToken, remoteStartId, idempotencyKey, null);
    }

    public StationCommand requestDriverStartTransaction(
            String stationId, int evseId, String driverSubjectId, String idempotencyKey
    ) {
        return requestStartTransaction(stationId, evseId, driverSubjectId, null, idempotencyKey,
                Objects.requireNonNull(driverSubjectId));
    }

    private StationCommand requestStartTransaction(
            String stationId, int evseId, String idToken, String remoteStartId, String idempotencyKey,
            String driverSubjectId
    ) {
        if (evseId < 0) {
            throw new IllegalArgumentException("evseId must not be negative: " + evseId);
        }
        if (idToken == null || idToken.isBlank() || idToken.length() > 36) {
            throw new IllegalArgumentException("idToken must contain 1 to 36 characters");
        }
        String storedKey = normalizeIdempotencyKey(idempotencyKey);
        boolean callerSuppliedRemoteStart = remoteStartId != null && !remoteStartId.isBlank();
        Integer suppliedRemoteStartId = callerSuppliedRemoteStart ? parseRemoteStartId(remoteStartId) : null;
        String tokenFingerprint = dispatchSealer.fingerprint(idToken);

        if (storedKey != null) {
            var existing = repository.findByStationIdAndIdempotencyKey(stationId, storedKey);
            if (existing.isPresent()) {
                return toDomain(checkConflictAndReturn(
                        existing.get(), evseId, suppliedRemoteStartId, tokenFingerprint, driverSubjectId, null,
                        "RequestStartTransaction", storedKey));
            }
        }

        DataIntegrityViolationException lastConflict = null;
        // Allocate from the durable counter, then persist+dispatch via the existing
        // createStartCommand path (synchronous dispatch when no outer transaction).
        for (int attempt = 0; attempt < 5; attempt++) {
            int parsedRemoteStartId;
            if (callerSuppliedRemoteStart) {
                parsedRemoteStartId = suppliedRemoteStartId;
                transactionTemplate.executeWithoutResult(status ->
                        remoteStartIdAllocator.ensureAtLeast(stationId, suppliedRemoteStartId));
            } else {
                parsedRemoteStartId = transactionTemplate.execute(status ->
                        remoteStartIdAllocator.allocateNext(stationId));
            }
            try {
                return toDomain(createStartCommand(
                        stationId, evseId, idToken, parsedRemoteStartId, storedKey, tokenFingerprint, driverSubjectId));
            } catch (DataIntegrityViolationException dive) {
                lastConflict = dive;
                if (storedKey != null) {
                    var conflict = repository.findByStationIdAndIdempotencyKey(stationId, storedKey);
                    if (conflict.isPresent()) {
                        return toDomain(checkConflictAndReturn(
                                conflict.get(), evseId, suppliedRemoteStartId, tokenFingerprint, driverSubjectId, null,
                                "RequestStartTransaction", storedKey));
                    }
                }
                if (isConstraint(dive, "uq_station_commands_open_remote_start")) {
                    if (callerSuppliedRemoteStart) {
                        throw new IllegalArgumentException(
                                "remoteStartId is already active: " + suppliedRemoteStartId);
                    }
                    continue;
                }
                throw dive;
            }
        }
        throw lastConflict;
    }

    public StationCommand requestStopTransaction(
            String stationId,
            String transactionId,
            String idempotencyKey
    ) {
        if (transactionId == null || transactionId.isBlank() || transactionId.length() > 255) {
            throw new IllegalArgumentException("transactionId must contain 1 to 255 characters");
        }
        String storedKey = normalizeIdempotencyKey(idempotencyKey);
        if (storedKey != null) {
            var existing = repository.findByStationIdAndIdempotencyKey(stationId, storedKey);
            if (existing.isPresent()) {
                return toDomain(checkConflictAndReturn(
                        existing.get(), null, null, null, null, transactionId, "RequestStopTransaction", storedKey));
            }
        }

        try {
            return toDomain(createStopCommand(stationId, transactionId, storedKey));
        } catch (DataIntegrityViolationException dive) {
            if (storedKey != null && isConstraint(dive, "uq_station_commands_idempotency")) {
                var conflict = repository.findByStationIdAndIdempotencyKey(stationId, storedKey);
                if (conflict.isPresent()) {
                    return toDomain(checkConflictAndReturn(
                            conflict.get(), null, null, null, null, transactionId, "RequestStopTransaction", storedKey));
                }
            }
            throw dive;
        }
    }

    private StationCommandEntity createStartCommand(
            String stationId,
            int evseId,
            String idToken,
            int remoteStartId,
            String idempotencyKey,
            String tokenFingerprint,
            String driverSubjectId
    ) {
        UUID commandId = UUID.randomUUID();
        String messageId = UUID.randomUUID().toString();
        Instant now = Instant.now();

        var wireNode = jsonMapper.createObjectNode();
        if (evseId > 0) {
            wireNode.put("evseId", evseId);
        }
        wireNode.put("remoteStartId", remoteStartId);
        var wireIdToken = wireNode.putObject("idToken");
        wireIdToken.put("idToken", idToken);
        wireIdToken.put("type", "ISO14443");
        String wirePayloadJson = jsonMapper.writeValueAsString(wireNode);

        var persistedNode = jsonMapper.createObjectNode();
        persistedNode.put("evseId", evseId);
        persistedNode.put("remoteStartId", remoteStartId);
        var persistedIdToken = persistedNode.putObject("idToken");
        persistedIdToken.put("idToken", "[REDACTED]");
        persistedIdToken.put("type", "ISO14443");

        var entity = new StationCommandEntity(
                commandId,
                stationId,
                messageId,
                "RequestStartTransaction",
                CommandStatus.REQUESTED,
                idempotencyKey,
                jsonMapper.writeValueAsString(persistedNode),
                now,
                now.plus(DEFAULT_COMMAND_TIMEOUT)
        );
        entity.setRemoteStartId(remoteStartId);
        entity.setEvseId(evseId);
        entity.setOrganizationId(organizationId(stationId));
        entity.setTokenFingerprint(tokenFingerprint);
        entity.setDriverSubjectId(driverSubjectId);
        var dispatch = new StationCommandDispatchEntity(
                commandId,
                stationId,
                messageId,
                "RequestStartTransaction",
                dispatchSealer.seal(wirePayloadJson),
                now
        );
        return persistAndDispatch(entity, dispatch);
    }

    private StationCommandEntity createStopCommand(String stationId, String transactionId, String idempotencyKey) {
        StopCommandPrepared prepared;
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            prepared = prepareStopCommand(stationId, transactionId, idempotencyKey);
            StationCommandEntity saved = repository.saveAndFlush(prepared.entity());
            dispatchRepository.saveAndFlush(prepared.dispatch());
            UUID commandId = saved.getId();
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    dispatchRelay.dispatch(commandId);
                }
            });
            return saved;
        }
        StationCommandEntity committed = transactionTemplate.execute(status -> {
            StopCommandPrepared built = prepareStopCommand(stationId, transactionId, idempotencyKey);
            StationCommandEntity saved = repository.saveAndFlush(built.entity());
            dispatchRepository.saveAndFlush(built.dispatch());
            return saved;
        });
        return dispatchRelay.dispatch(committed.getId());
    }

    private StopCommandPrepared prepareStopCommand(String stationId, String transactionId, String idempotencyKey) {
        StopOwnership ownership = requireStopOwnership(stationId, transactionId);

        UUID commandId = UUID.randomUUID();
        String messageId = UUID.randomUUID().toString();
        Instant now = Instant.now();
        var payloadNode = jsonMapper.createObjectNode();
        payloadNode.put("transactionId", transactionId);
        String payloadJson = jsonMapper.writeValueAsString(payloadNode);

        var entity = new StationCommandEntity(
                commandId,
                stationId,
                messageId,
                "RequestStopTransaction",
                CommandStatus.REQUESTED,
                idempotencyKey,
                payloadJson,
                now,
                now.plus(DEFAULT_COMMAND_TIMEOUT)
        );
        entity.setTransactionId(transactionId);
        entity.setOrganizationId(organizationId(stationId));
        if (ownership.evseId() != null) {
            entity.setEvseId(ownership.evseId());
        }
        var dispatch = new StationCommandDispatchEntity(
                commandId,
                stationId,
                messageId,
                "RequestStopTransaction",
                dispatchSealer.seal(payloadJson),
                now
        );
        return new StopCommandPrepared(entity, dispatch);
    }

    private record StopCommandPrepared(StationCommandEntity entity, StationCommandDispatchEntity dispatch) {}

    /**
     * Refuse RequestStopTransaction before any wire dispatch unless this station owns an
     * ACTIVE charging transaction, or an Accepted/Observed remote-start that already
     * recorded the same OCPP transaction id (Accepted-before-Started path).
     */
    private StopOwnership requireStopOwnership(String stationId, String transactionId) {
        if (chargingTransactionRepository != null) {
            Optional<ChargingTransactionEntity> existing =
                    chargingTransactionRepository.findByIdForUpdate(stationId, transactionId);
            if (existing.isPresent()) {
                ChargingTransactionEntity transaction = existing.get();
                if (transaction.getStatus() != TransactionStatus.ACTIVE) {
                    throw new IllegalArgumentException(
                            "Transaction is not active for stop: " + transactionId);
                }
                return new StopOwnership(transaction.getEvseId());
            }
        }

        List<StationCommandEntity> owningStarts = repository.findByStationIdAndActionAndTransactionIdAndStatusIn(
                stationId,
                "RequestStartTransaction",
                transactionId,
                List.of(CommandStatus.ACCEPTED, CommandStatus.OBSERVED));
        if (!owningStarts.isEmpty()) {
            return new StopOwnership(owningStarts.getFirst().getEvseId());
        }

        throw new IllegalArgumentException(
                "Unknown or unowned transaction for stop on station " + stationId + ": " + transactionId);
    }

    private record StopOwnership(Integer evseId) {}

    private StationCommandEntity persistAndDispatch(
            StationCommandEntity entity,
            StationCommandDispatchEntity dispatch
    ) {
        if (TransactionSynchronizationManager.isActualTransactionActive()) {
            StationCommandEntity saved = repository.saveAndFlush(entity);
            dispatchRepository.saveAndFlush(dispatch);
            UUID commandId = saved.getId();
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    dispatchRelay.dispatch(commandId);
                }
            });
            return saved;
        }

        StationCommandEntity committed = transactionTemplate.execute(status -> {
            StationCommandEntity saved = repository.saveAndFlush(entity);
            dispatchRepository.saveAndFlush(dispatch);
            return saved;
        });
        return dispatchRelay.dispatch(committed.getId());
    }

    private StationCommandEntity checkConflictAndReturn(
            StationCommandEntity entity,
            Integer evseId,
            Integer remoteStartId,
            String tokenFingerprint,
            String driverSubjectId,
            String transactionId,
            String expectedAction,
            String idempotencyKey
    ) {
        if (!expectedAction.equals(entity.getAction())) {
            throw new ConflictingCommandException("Conflicting action for idempotency key " + idempotencyKey);
        }
        if (!Objects.equals(driverSubjectId, entity.getDriverSubjectId())) {
            throw new ConflictingCommandException("Conflicting driver subject for idempotency key " + idempotencyKey);
        }
        if (evseId != null && entity.getEvseId() != null && !evseId.equals(entity.getEvseId())) {
            throw new ConflictingCommandException("Conflicting evseId for idempotency key " + idempotencyKey);
        }
        if (remoteStartId != null && entity.getRemoteStartId() != null && !remoteStartId.equals(entity.getRemoteStartId())) {
            throw new ConflictingCommandException("Conflicting remoteStartId for idempotency key " + idempotencyKey);
        }
        if (tokenFingerprint != null) {
            if (entity.getTokenFingerprint() == null || entity.getTokenFingerprint().isBlank()) {
                // Safe backfill for legacy rows that predate token_fingerprint persistence.
                entity.setTokenFingerprint(tokenFingerprint);
                repository.saveAndFlush(entity);
            } else if (!dispatchSealer.sameFingerprint(tokenFingerprint, entity.getTokenFingerprint())) {
                throw new ConflictingCommandException("Conflicting idToken for idempotency key " + idempotencyKey);
            }
        }
        if (transactionId != null && entity.getTransactionId() != null && !transactionId.equals(entity.getTransactionId())) {
            throw new ConflictingCommandException("Conflicting transactionId for idempotency key " + idempotencyKey);
        }
        return entity;
    }

    private int parseRemoteStartId(String remoteStartId) {
        try {
            int parsed = Integer.parseInt(remoteStartId.trim());
            if (parsed <= 0) {
                throw new IllegalArgumentException("remoteStartId must be positive: " + remoteStartId);
            }
            return parsed;
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException("Invalid remoteStartId: " + remoteStartId, exception);
        }
    }

    private String normalizeIdempotencyKey(String idempotencyKey) {
        if (idempotencyKey == null || idempotencyKey.isBlank()) {
            return null;
        }
        if (idempotencyKey.length() > 128) {
            throw new IllegalArgumentException("idempotencyKey must be at most 128 characters");
        }
        return idempotencyKey;
    }

    private String organizationId(String stationId) {
        if (chargingStationRepository == null || stationId == null) {
            return null;
        }
        return chargingStationRepository.findById(stationId)
                .map(station -> station.getOrganizationId())
                .orElse(null);
    }

    private boolean isConstraint(DataIntegrityViolationException exception, String constraintName) {
        Throwable cursor = exception;
        while (cursor != null) {
            if (cursor instanceof PSQLException postgres
                    && postgres.getServerErrorMessage() != null
                    && constraintName.equals(postgres.getServerErrorMessage().getConstraint())) {
                return true;
            }
            if (cursor instanceof org.hibernate.exception.ConstraintViolationException constraint
                    && constraintName.equals(constraint.getConstraintName())) {
                return true;
            }
            String message = cursor.getMessage();
            if (message != null && message.contains(constraintName)) {
                return true;
            }
            cursor = cursor.getCause();
        }
        return false;
    }

    @Transactional
    public void handleCommandResponse(
            String stationId,
            String messageId,
            String responsePayload
    ) {
        var existing = repository.findByStationIdAndMessageId(stationId, messageId);
        if (existing.isEmpty()) {
            log.warn("Received response for unknown command messageId={}", messageId);
            return;
        }

        var entity = existing.get();

        // An affirmative charger response can arrive after the matching Started event.
        if (entity.getStatus() == CommandStatus.OBSERVED && entity.getDriverStartedAt() != null
                && entity.getRespondedAt() == null) {
            entity.setRespondedAt(Instant.now());
            entity.setResponsePayload(responsePayload);
            linkDriverOwnership(entity);
            return;
        }

        // Terminal & Observed state protection: Never overwrite terminal or observed states
        if (entity.getStatus() == CommandStatus.OBSERVED
                || entity.getStatus() == CommandStatus.TIMED_OUT
                || entity.getStatus() == CommandStatus.REJECTED
                || entity.getStatus() == CommandStatus.UNCERTAIN) {
            log.warn("Ignoring late CALL_RESULT for command {} in terminal/observed state {}", entity.getId(), entity.getStatus());
            return;
        }

        if (entity.getStatus() == CommandStatus.ACCEPTED) {
            // Duplicate CALL_RESULT: idempotent no-op
            return;
        }

        entity.setRespondedAt(Instant.now());
        entity.setResponsePayload(responsePayload);

        boolean isAccepted = false;
        try {
            var node = jsonMapper.readTree(responsePayload);
            if (node.has("status") && "Accepted".equalsIgnoreCase(node.get("status").asText())) {
                isAccepted = true;
                var transactionId = node.get("transactionId");
                if ("RequestStartTransaction".equals(entity.getAction()) && transactionId != null
                        && transactionId.isTextual() && isValidTransactionId(transactionId.asText())) {
                    entity.setTransactionId(transactionId.asText());
                }
            }
        } catch (Exception ex) {
            log.warn("Invalid CALL_RESULT for command {}", entity.getId());
        }

        entity.setStatus(isAccepted ? CommandStatus.ACCEPTED : CommandStatus.REJECTED);
        repository.save(entity);
    }

    @Transactional
    public void handleCommandError(
            String stationId,
            String messageId,
            String errorCode,
            String errorDescription
    ) {
        var existing = repository.findByStationIdAndMessageId(stationId, messageId);
        if (existing.isEmpty()) {
            return;
        }

        var entity = existing.get();

        if (entity.getStatus() == CommandStatus.OBSERVED && entity.getDriverStartedAt() != null
                && entity.getRespondedAt() == null) {
            entity.setRespondedAt(Instant.now());
            return;
        }

        if (entity.getStatus() == CommandStatus.OBSERVED
                || entity.getStatus() == CommandStatus.TIMED_OUT
                || entity.getStatus() == CommandStatus.REJECTED
                || entity.getStatus() == CommandStatus.UNCERTAIN) {
            log.warn("Ignoring late CALL_ERROR for command {} in terminal/observed state {}", entity.getId(), entity.getStatus());
            return;
        }

        if (entity.getStatus() == CommandStatus.ACCEPTED) {
            log.warn("Ignoring late CALL_ERROR for already accepted command {}", entity.getId());
            return;
        }

        entity.setRespondedAt(Instant.now());
        var errorPayload = jsonMapper.createObjectNode();
        errorPayload.put("error", errorCode);
        entity.setResponsePayload(jsonMapper.writeValueAsString(errorPayload));
        entity.setStatus(CommandStatus.REJECTED);
        repository.save(entity);
    }

    @Transactional
    public void correlateTransactionEvent(
            String stationId,
            String transactionId,
            String eventType,
            String triggerReason,
            Integer remoteStartId,
            Integer evseId
    ) {
        if (!isValidTransactionId(transactionId)) {
            return;
        }

        boolean startObservation = "Started".equals(eventType)
                || ("Updated".equals(eventType) && "RemoteStart".equals(triggerReason));
        if (startObservation && remoteStartId != null && remoteStartId > 0
                && evseId != null && evseId > 0) {
            var candidates = repository.findFirst2ByStationIdAndActionAndRemoteStartIdOrderById(
                    stationId, "RequestStartTransaction", remoteStartId);
            if (candidates.size() == 1) {
                var command = candidates.getFirst();
                Integer expectedEvse = command.getEvseId();
                if (expectedEvse != null && (expectedEvse == 0 || expectedEvse.equals(evseId))
                        && (command.getTransactionId() == null || command.getTransactionId().equals(transactionId))) {
                    boolean driverStarted = command.getDriverSubjectId() != null && "Started".equals(eventType)
                            && "RemoteStart".equals(triggerReason) && expectedEvse.equals(evseId)
                            && List.of(CommandStatus.REQUESTED, CommandStatus.PENDING, CommandStatus.ACCEPTED)
                                    .contains(command.getStatus());
                    observe(command, transactionId);
                    if (driverStarted) {
                        command.setDriverStartedAt(command.getObservedAt());
                        linkDriverOwnership(command);
                    }
                }
            }
        } else if (("Ended".equals(eventType) || "Updated".equals(eventType))
                && "RemoteStop".equals(triggerReason)) {
            var candidates = repository.findFirst2ByStationIdAndActionAndTransactionIdOrderById(
                    stationId, "RequestStopTransaction", transactionId);
            if (candidates.size() == 1) {
                observe(candidates.getFirst(), transactionId);
            }
        }
    }

    private void linkDriverOwnership(StationCommandEntity command) {
        if (command.getOrganizationId() == null || command.getResponsePayload() == null) {
            return;
        }
        JsonNode response;
        try {
            response = jsonMapper.readTree(command.getResponsePayload());
        } catch (JacksonException ex) {
            log.warn("Invalid driver start CALL_RESULT for command {}", command.getId());
            return;
        }
        if (response == null || !"Accepted".equalsIgnoreCase(response.path("status").asText())) {
            return;
        }
        var reportedId = response.path("transactionId");
        if (!reportedId.isMissingNode() && !reportedId.isNull()
                && (!reportedId.isTextual() || !command.getTransactionId().equals(reportedId.asText()))) {
            return;
        }
        driverOwnership.linkObservedRemoteStart(UUID.randomUUID().toString(), command.getOrganizationId(),
                command.getDriverSubjectId(), command.getStationId(), command.getTransactionId(),
                command.getDriverStartedAt(), command.getTokenFingerprint());
    }

    private void observe(StationCommandEntity command, String transactionId) {
        switch (command.getStatus()) {
            case REQUESTED, PENDING, ACCEPTED, TIMED_OUT, UNCERTAIN -> {
                command.setStatus(CommandStatus.OBSERVED);
                command.setObservedAt(Instant.now());
                command.setTransactionId(transactionId);
            }
            case REJECTED, OBSERVED -> { }
        }
    }

    @Transactional
    public void handleStationDisconnect(String stationId) {
        // PENDING was already written to the charger, so the outcome is uncertain.
        // REQUESTED still has an unpublished sealed dispatch and must remain recoverable.
        repository.updateDisconnectedCommands(stationId, CommandStatus.PENDING, CommandStatus.UNCERTAIN,
                "{\"status\":\"Uncertain\",\"reason\":\"Station disconnected before response\"}");
    }

    public int recoverOutstandingDispatches(String stationId) {
        return dispatchRelay.recoverForStation(stationId);
    }

    @Transactional
    public void checkTimeouts(String stationId) {
        Instant now = Instant.now();
        abandonExpiredRequested(repository.findExpiredIds(stationId, CommandStatus.REQUESTED, now));
        repository.updateExpiredCommands(stationId, List.of(CommandStatus.REQUESTED, CommandStatus.PENDING),
                CommandStatus.TIMED_OUT, now);
    }

    /**
     * Marks expired REQUESTED and PENDING commands as TIMED_OUT.
     * A timeout is not a charger rejection. Unpublished sealed dispatches are abandoned so a later
     * reconnect cannot send a command that has already expired.
     */
    @Transactional
    public int checkTimeouts() {
        Instant now = Instant.now();
        List<UUID> expiredRequested = repository.findExpiredIds(CommandStatus.REQUESTED, now);
        abandonExpiredRequested(expiredRequested);
        return repository.updateExpiredCommands(
                List.of(CommandStatus.REQUESTED, CommandStatus.PENDING),
                CommandStatus.TIMED_OUT,
                now);
    }

    private void abandonExpiredRequested(List<UUID> commandIds) {
        for (UUID commandId : commandIds) {
            dispatchRelay.abandonUnpublished(commandId, "timed_out");
        }
    }

    private static boolean isValidTransactionId(String transactionId) {
        return transactionId != null && !transactionId.isBlank() && transactionId.length() <= 36;
    }

    public Optional<StationCommand> getCommand(UUID commandId) {
        return repository.findById(commandId).map(this::toDomain);
    }

    public List<StationCommand> getCommands(
            String organizationId,
            String stationId,
            int page,
            int size
    ) {
        validateStationTenant(organizationId, stationId);
        int boundedSize = Math.max(1, Math.min(size <= 0 ? 50 : size, 100));
        int boundedPage = Math.max(0, page);
        var pageable = PageRequest.of(boundedPage, boundedSize, Sort.by(Sort.Direction.DESC, "requestedAt"));
        return repository.findByStationId(stationId, pageable)
                .stream()
                .map(this::toDomain)
                .toList();
    }

    public List<StationCommand> getCommands(String stationId) {
        return getCommands(null, stationId, 0, 50);
    }

    private void validateStationTenant(String organizationId, String stationId) {
        if (organizationId == null || organizationId.isBlank() || chargingStationRepository == null) {
            return;
        }
        var station = chargingStationRepository.findById(stationId);
        if (station.isEmpty() || station.get().getOrganizationId() == null || !station.get().getOrganizationId().equals(organizationId)) {
            throw new TenantAccessDeniedException("Station " + stationId + " does not belong to organization " + organizationId);
        }
    }

    private StationCommand toDomain(StationCommandEntity entity) {
        return new StationCommand(
                entity.getId(),
                entity.getStationId(),
                entity.getMessageId(),
                entity.getAction(),
                entity.getStatus(),
                entity.getIdempotencyKey(),
                entity.getPayload(),
                entity.getResponsePayload(),
                entity.getTransactionId(),
                entity.getRequestedAt(),
                entity.getExpiresAt(),
                entity.getRespondedAt(),
                entity.getObservedAt(),
                entity.getRemoteStartId(),
                entity.getEvseId()
        );
    }
}
