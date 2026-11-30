package com.voltgrid.station.application;

import com.voltgrid.station.application.security.TenantAccessDeniedException;
import com.voltgrid.station.domain.CommandStatus;
import com.voltgrid.station.domain.StationCommand;
import com.voltgrid.station.infrastructure.persistence.jpa.ChargingStationJpaRepository;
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
import tools.jackson.databind.json.JsonMapper;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

@Service
public class StationCommandService {

    private static final Logger log = LoggerFactory.getLogger(StationCommandService.class);
    private static final Duration DEFAULT_COMMAND_TIMEOUT = Duration.ofSeconds(30);

    private final StationCommandJpaRepository repository;
    private final ChargingStationJpaRepository chargingStationRepository;
    private final StationCommandDispatchRepository dispatchRepository;
    private final CommandDispatchSealer dispatchSealer;
    private final StationCommandDispatchRelay dispatchRelay;
    private final JsonMapper jsonMapper;
    private final TransactionTemplate transactionTemplate;

    @Autowired
    public StationCommandService(
            StationCommandJpaRepository repository,
            @Autowired(required = false) ChargingStationJpaRepository chargingStationRepository,
            StationCommandDispatchRepository dispatchRepository,
            CommandDispatchSealer dispatchSealer,
            StationCommandDispatchRelay dispatchRelay,
            JsonMapper jsonMapper,
            PlatformTransactionManager transactionManager
    ) {
        this.repository = repository;
        this.chargingStationRepository = chargingStationRepository;
        this.dispatchRepository = dispatchRepository;
        this.dispatchSealer = dispatchSealer;
        this.dispatchRelay = dispatchRelay;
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
                        existing.get(), evseId, suppliedRemoteStartId, tokenFingerprint, null,
                        "RequestStartTransaction", storedKey));
            }
        }

        DataIntegrityViolationException lastConflict = null;
        for (int attempt = 0; attempt < 5; attempt++) {
            int parsedRemoteStartId = suppliedRemoteStartId != null
                    ? suppliedRemoteStartId
                    : ThreadLocalRandom.current().nextInt(1, Integer.MAX_VALUE);
            try {
                return toDomain(createStartCommand(
                        stationId, evseId, idToken, parsedRemoteStartId, storedKey, tokenFingerprint));
            } catch (DataIntegrityViolationException dive) {
                lastConflict = dive;
                if (storedKey != null) {
                    var conflict = repository.findByStationIdAndIdempotencyKey(stationId, storedKey);
                    if (conflict.isPresent()) {
                        return toDomain(checkConflictAndReturn(
                                conflict.get(), evseId, suppliedRemoteStartId, tokenFingerprint, null,
                                "RequestStartTransaction", storedKey));
                    }
                }
                if (isConstraint(dive, "uq_station_commands_open_remote_start")) {
                    if (callerSuppliedRemoteStart) {
                        throw new IllegalArgumentException("remoteStartId is already active: " + suppliedRemoteStartId);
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
                        existing.get(), null, null, null, transactionId, "RequestStopTransaction", storedKey));
            }
        }

        try {
            return toDomain(createStopCommand(stationId, transactionId, storedKey));
        } catch (DataIntegrityViolationException dive) {
            if (storedKey != null && isConstraint(dive, "uq_station_commands_idempotency")) {
                var conflict = repository.findByStationIdAndIdempotencyKey(stationId, storedKey);
                if (conflict.isPresent()) {
                    return toDomain(checkConflictAndReturn(
                            conflict.get(), null, null, null, transactionId, "RequestStopTransaction", storedKey));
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
            String tokenFingerprint
    ) {
        UUID commandId = UUID.randomUUID();
        String messageId = UUID.randomUUID().toString();
        Instant now = Instant.now();

        var wireNode = jsonMapper.createObjectNode();
        wireNode.put("evseId", evseId);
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
        var dispatch = new StationCommandDispatchEntity(
                commandId,
                stationId,
                messageId,
                "RequestStopTransaction",
                dispatchSealer.seal(payloadJson),
                now
        );
        return persistAndDispatch(entity, dispatch);
    }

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
            String transactionId,
            String expectedAction,
            String idempotencyKey
    ) {
        if (!expectedAction.equals(entity.getAction())) {
            throw new ConflictingCommandException("Conflicting action for idempotency key " + idempotencyKey);
        }
        if (evseId != null && entity.getEvseId() != null && !evseId.equals(entity.getEvseId())) {
            throw new ConflictingCommandException("Conflicting evseId for idempotency key " + idempotencyKey);
        }
        if (remoteStartId != null && entity.getRemoteStartId() != null && !remoteStartId.equals(entity.getRemoteStartId())) {
            throw new ConflictingCommandException("Conflicting remoteStartId for idempotency key " + idempotencyKey);
        }
        if (tokenFingerprint != null && entity.getTokenFingerprint() != null
                && !dispatchSealer.sameFingerprint(tokenFingerprint, entity.getTokenFingerprint())) {
            throw new ConflictingCommandException("Conflicting idToken for idempotency key " + idempotencyKey);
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
            }
        } catch (Exception ex) {
            log.warn("Error parsing CALL_RESULT payload: {}", responsePayload);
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
        entity.setResponsePayload("{\"error\":\"" + errorCode + "\",\"description\":\"" + errorDescription + "\"}");
        entity.setStatus(CommandStatus.REJECTED);
        repository.save(entity);
    }

    @Transactional
    public void correlateTransactionEvent(
            String stationId,
            String transactionId,
            String eventType,
            Integer remoteStartId,
            Integer evseId
    ) {
        if ("Started".equalsIgnoreCase(eventType)) {
            if (remoteStartId != null && remoteStartId > 0) {
                var candidate = repository.findByStationIdAndActionAndRemoteStartIdAndStatus(
                        stationId,
                        "RequestStartTransaction",
                        remoteStartId,
                        CommandStatus.ACCEPTED
                );
                candidate.ifPresent(entity -> {
                    entity.setStatus(CommandStatus.OBSERVED);
                    entity.setObservedAt(Instant.now());
                    entity.setTransactionId(transactionId);
                    repository.save(entity);
                    log.info("Correlated RequestStartTransaction {} with remoteStartId {} to transactionId {}",
                            entity.getId(), remoteStartId, transactionId);
                });
            } else {
                // If remoteStartId was not included in event, this is an unrelated local or autonomous transaction.
                // It MUST NOT correlate with or overwrite remote start commands.
                log.debug("TransactionEvent Started for station {} has no remoteStartId, skipping command correlation", stationId);
            }
        } else if ("Ended".equalsIgnoreCase(eventType)) {
            if (transactionId != null && !transactionId.isBlank()) {
                var candidate = repository.findByStationIdAndActionAndTransactionIdAndStatus(
                        stationId,
                        "RequestStopTransaction",
                        transactionId,
                        CommandStatus.ACCEPTED
                );
                candidate.ifPresent(entity -> {
                    entity.setStatus(CommandStatus.OBSERVED);
                    entity.setObservedAt(Instant.now());
                    repository.save(entity);
                    log.info("Correlated RequestStopTransaction {} to transactionId {}", entity.getId(), transactionId);
                });
            }
        }
    }

    public void correlateTransactionEvent(
            String stationId,
            String transactionId,
            String eventType
    ) {
        correlateTransactionEvent(stationId, transactionId, eventType, null, null);
    }

    @Transactional
    public void handleStationDisconnect(String stationId) {
        var pending = repository.findByStationIdAndStatus(stationId, CommandStatus.PENDING);
        for (var entity : pending) {
            entity.setStatus(CommandStatus.UNCERTAIN);
            entity.setResponsePayload("{\"status\":\"Uncertain\",\"reason\":\"Station disconnected before response\"}");
            repository.save(entity);
            log.info("Marked pending command {} as UNCERTAIN due to station disconnect", entity.getId());
        }

        var requested = repository.findByStationIdAndStatus(stationId, CommandStatus.REQUESTED);
        for (var entity : requested) {
            entity.setStatus(CommandStatus.REJECTED);
            entity.setResponsePayload("{\"status\":\"Rejected\",\"reason\":\"Station disconnected before dispatch\"}");
            repository.save(entity);
        }
    }

    @Transactional
    public void checkTimeouts(String stationId) {
        Instant now = Instant.now();
        var pending = repository.findByStationIdAndStatus(stationId, CommandStatus.PENDING);
        for (var entity : pending) {
            if (entity.getExpiresAt().isBefore(now)) {
                entity.setStatus(CommandStatus.TIMED_OUT);
                repository.save(entity);
            }
        }

        var requested = repository.findByStationIdAndStatus(stationId, CommandStatus.REQUESTED);
        for (var entity : requested) {
            if (entity.getExpiresAt().isBefore(now)) {
                entity.setStatus(CommandStatus.TIMED_OUT);
                repository.save(entity);
            }
        }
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
