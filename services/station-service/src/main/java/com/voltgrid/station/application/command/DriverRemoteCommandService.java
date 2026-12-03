package com.voltgrid.station.application.command;

import com.voltgrid.station.application.StationConnectorReader;
import com.voltgrid.station.application.freshness.ConnectorStatusFreshnessEvaluator;
import com.voltgrid.station.domain.StationCommand;
import com.voltgrid.station.domain.StationConnector;
import com.voltgrid.station.domain.command.DriverCommandDecision;
import com.voltgrid.station.domain.command.DriverCommandDisposition;
import com.voltgrid.station.domain.command.LiveHardwareDispatchMode;
import com.voltgrid.station.domain.freshness.StatusFreshness;
import com.voltgrid.station.infrastructure.persistence.jpa.DriverSessionOwnershipJpaRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * DRV-04 driver remote start/stop.
 * Validates QR/manual target, ownership markers, capability, and freshness.
 * Production default {@link #DISPATCH_MODE} stays {@link LiveHardwareDispatchMode#DISABLED}.
 * Sandbox {@link LiveHardwareDispatchMode#SIMULATOR} may enqueue via
 * {@link RemoteStationCommandService} (OPS-01 durable path) — never physical LIVE hardware.
 */
@Service
public class DriverRemoteCommandService {

    /** Production default documented for Mac/static contracts — never LIVE. */
    public static final LiveHardwareDispatchMode DISPATCH_MODE = LiveHardwareDispatchMode.DISABLED;

    private final ConnectorCommandCapabilityGate capabilityGate;
    private final StationConnectorReader connectorReader;
    private final ConnectorStatusFreshnessEvaluator freshnessEvaluator;
    private final Clock clock;
    private final RemoteStationCommandService remoteStationCommandService;
    private final DriverSessionOwnershipJpaRepository sessionOwnership;
    private final LiveHardwareDispatchMode configuredMode;

    @Autowired
    public DriverRemoteCommandService(
            ConnectorCommandCapabilityGate capabilityGate,
            StationConnectorReader connectorReader,
            ConnectorStatusFreshnessEvaluator freshnessEvaluator,
            Clock clock,
            RemoteStationCommandService remoteStationCommandService,
            DriverSessionOwnershipJpaRepository sessionOwnership,
            @Value("${voltgrid.driver.live-hardware-dispatch-mode:DISABLED}") String configuredModeName
    ) {
        this(
                capabilityGate,
                connectorReader,
                freshnessEvaluator,
                clock,
                remoteStationCommandService,
                sessionOwnership,
                parseMode(configuredModeName)
        );
    }

    /** Test / explicit-mode constructor. */
    DriverRemoteCommandService(
            ConnectorCommandCapabilityGate capabilityGate,
            StationConnectorReader connectorReader,
            ConnectorStatusFreshnessEvaluator freshnessEvaluator,
            Clock clock,
            RemoteStationCommandService remoteStationCommandService,
            DriverSessionOwnershipJpaRepository sessionOwnership,
            LiveHardwareDispatchMode configuredMode
    ) {
        this.capabilityGate = capabilityGate;
        this.connectorReader = connectorReader;
        this.freshnessEvaluator = freshnessEvaluator;
        this.clock = clock;
        this.remoteStationCommandService = remoteStationCommandService;
        this.sessionOwnership = sessionOwnership;
        this.configuredMode = Objects.requireNonNull(configuredMode, "configuredMode");
        if (configuredMode != LiveHardwareDispatchMode.DISABLED
                && configuredMode != LiveHardwareDispatchMode.SIMULATOR) {
            throw new IllegalArgumentException("unsupported dispatch mode: " + configuredMode);
        }
    }

    public LiveHardwareDispatchMode dispatchMode() {
        return configuredMode;
    }

    public DriverCommandDecision requestStart(
            String stationId,
            Integer evseId,
            String driverSubjectId,
            String idempotencyKey
    ) {
        if (isBlank(stationId) || evseId == null || evseId <= 0) {
            return deny(
                    DriverCommandDisposition.DENIED_INVALID_TARGET,
                    ConnectorCommandCapabilityGate.ACTION_REQUEST_START,
                    stationId,
                    evseId,
                    idempotencyKey,
                    "stationId and positive evseId are required (QR is a selector, not authorization)"
            );
        }
        if (isBlank(driverSubjectId)) {
            return deny(
                    DriverCommandDisposition.DENIED_MISSING_OWNERSHIP,
                    ConnectorCommandCapabilityGate.ACTION_REQUEST_START,
                    stationId,
                    evseId,
                    idempotencyKey,
                    "driver ownership subject is required"
            );
        }
        if (isBlank(idempotencyKey)) {
            return deny(
                    DriverCommandDisposition.DENIED_MISSING_IDEMPOTENCY_KEY,
                    ConnectorCommandCapabilityGate.ACTION_REQUEST_START,
                    stationId,
                    evseId,
                    idempotencyKey,
                    "idempotency key is required"
            );
        }

        try {
            capabilityGate.assertAllowed(
                    stationId, evseId, ConnectorCommandCapabilityGate.ACTION_REQUEST_START
            );
        } catch (UnsupportedStationCommandException error) {
            return deny(
                    DriverCommandDisposition.DENIED_UNSUPPORTED_CAPABILITY,
                    ConnectorCommandCapabilityGate.ACTION_REQUEST_START,
                    stationId,
                    evseId,
                    idempotencyKey,
                    error.getMessage()
            );
        }

        StationConnector connector = findConnector(stationId, evseId);
        if (connector == null) {
            return deny(
                    DriverCommandDisposition.DENIED_INVALID_TARGET,
                    ConnectorCommandCapabilityGate.ACTION_REQUEST_START,
                    stationId,
                    evseId,
                    idempotencyKey,
                    "EVSE not found for station"
            );
        }

        Instant now = clock.instant();
        StatusFreshness freshness = freshnessEvaluator.evaluate(connector.statusUpdatedAt(), now);
        if (freshness != StatusFreshness.FRESH) {
            return deny(
                    DriverCommandDisposition.DENIED_STALE_OR_UNKNOWN_STATUS,
                    ConnectorCommandCapabilityGate.ACTION_REQUEST_START,
                    stationId,
                    evseId,
                    idempotencyKey,
                    "connector status freshness=" + freshness + " is not definitive"
            );
        }
        if (!freshnessEvaluator.isDefinitivelyAvailable(connector.status(), freshness)) {
            return deny(
                    DriverCommandDisposition.DENIED_NOT_DEFINITIVELY_AVAILABLE,
                    ConnectorCommandCapabilityGate.ACTION_REQUEST_START,
                    stationId,
                    evseId,
                    idempotencyKey,
                    "connector status=" + connector.status() + " is not definitively available"
            );
        }

        if (configuredMode != LiveHardwareDispatchMode.SIMULATOR) {
            return deny(
                    DriverCommandDisposition.DENIED_LIVE_HARDWARE_DISABLED,
                    ConnectorCommandCapabilityGate.ACTION_REQUEST_START,
                    stationId,
                    evseId,
                    idempotencyKey,
                    "live hardware dispatch mode is DISABLED"
            );
        }

        StationCommand command = remoteStationCommandService.requestStartTransaction(
                stationId,
                evseId,
                driverSubjectId,
                "drv-" + idempotencyKey,
                idempotencyKey
        );
        return accept(
                ConnectorCommandCapabilityGate.ACTION_REQUEST_START,
                stationId,
                evseId,
                idempotencyKey,
                command.id(),
                "SIMULATOR dispatch accepted onto OPS-01 durable path"
        );
    }

    public DriverCommandDecision requestStop(
            String organizationId,
            String stationId,
            String ownedSessionTransactionId,
            String driverSubjectId,
            String idempotencyKey
    ) {
        if (isBlank(stationId)) {
            return deny(
                    DriverCommandDisposition.DENIED_INVALID_TARGET,
                    ConnectorCommandCapabilityGate.ACTION_REQUEST_STOP,
                    stationId,
                    null,
                    idempotencyKey,
                    "stationId is required"
            );
        }
        if (isBlank(driverSubjectId)) {
            return deny(
                    DriverCommandDisposition.DENIED_MISSING_OWNERSHIP,
                    ConnectorCommandCapabilityGate.ACTION_REQUEST_STOP,
                    stationId,
                    null,
                    idempotencyKey,
                    "driver ownership subject is required"
            );
        }
        if (isBlank(ownedSessionTransactionId)) {
            return deny(
                    DriverCommandDisposition.DENIED_FOREIGN_OR_MISSING_SESSION,
                    ConnectorCommandCapabilityGate.ACTION_REQUEST_STOP,
                    stationId,
                    null,
                    idempotencyKey,
                    "stop requires an owned session transaction id"
            );
        }
        if (isBlank(idempotencyKey)) {
            return deny(
                    DriverCommandDisposition.DENIED_MISSING_IDEMPOTENCY_KEY,
                    ConnectorCommandCapabilityGate.ACTION_REQUEST_STOP,
                    stationId,
                    null,
                    idempotencyKey,
                    "idempotency key is required"
            );
        }

        try {
            capabilityGate.assertAllowed(
                    stationId, null, ConnectorCommandCapabilityGate.ACTION_REQUEST_STOP
            );
        } catch (UnsupportedStationCommandException error) {
            return deny(
                    DriverCommandDisposition.DENIED_UNSUPPORTED_CAPABILITY,
                    ConnectorCommandCapabilityGate.ACTION_REQUEST_STOP,
                    stationId,
                    null,
                    idempotencyKey,
                    error.getMessage()
            );
        }

        if (configuredMode != LiveHardwareDispatchMode.SIMULATOR) {
            return deny(
                    DriverCommandDisposition.DENIED_LIVE_HARDWARE_DISABLED,
                    ConnectorCommandCapabilityGate.ACTION_REQUEST_STOP,
                    stationId,
                    null,
                    idempotencyKey,
                    "live hardware dispatch mode is DISABLED; session=" + ownedSessionTransactionId
            );
        }

        if (!sessionOwnership.existsByOrganizationIdAndStationIdAndTransactionIdAndDriverSubjectId(
                organizationId, stationId, ownedSessionTransactionId, driverSubjectId)) {
            return deny(
                    DriverCommandDisposition.DENIED_FOREIGN_OR_MISSING_SESSION,
                    ConnectorCommandCapabilityGate.ACTION_REQUEST_STOP,
                    stationId,
                    null,
                    idempotencyKey,
                    "stop requires an owned session"
            );
        }

        StationCommand command = remoteStationCommandService.requestStopTransaction(
                stationId,
                ownedSessionTransactionId,
                idempotencyKey
        );
        return accept(
                ConnectorCommandCapabilityGate.ACTION_REQUEST_STOP,
                stationId,
                null,
                idempotencyKey,
                command.id(),
                "SIMULATOR stop accepted onto OPS-01 durable path; session=" + ownedSessionTransactionId
        );
    }

    private StationConnector findConnector(String stationId, int evseId) {
        List<StationConnector> connectors = connectorReader.findByStationId(stationId);
        return connectors.stream()
                .filter(connector -> connector.evseId() == evseId)
                .findFirst()
                .orElse(null);
    }

    private DriverCommandDecision deny(
            DriverCommandDisposition disposition,
            String action,
            String stationId,
            Integer evseId,
            String idempotencyKey,
            String detail
    ) {
        return new DriverCommandDecision(
                disposition,
                configuredMode,
                action,
                stationId,
                evseId,
                idempotencyKey,
                null,
                Objects.requireNonNullElse(detail, disposition.name())
        );
    }

    private DriverCommandDecision accept(
            String action,
            String stationId,
            Integer evseId,
            String idempotencyKey,
            UUID commandId,
            String detail
    ) {
        return new DriverCommandDecision(
                DriverCommandDisposition.ACCEPTED_FOR_DISPATCH,
                LiveHardwareDispatchMode.SIMULATOR,
                action,
                stationId,
                evseId,
                idempotencyKey,
                commandId,
                detail
        );
    }

    private static LiveHardwareDispatchMode parseMode(String configuredModeName) {
        if (configuredModeName == null || configuredModeName.isBlank()) {
            return LiveHardwareDispatchMode.DISABLED;
        }
        LiveHardwareDispatchMode mode = LiveHardwareDispatchMode.valueOf(configuredModeName.trim());
        if (mode != LiveHardwareDispatchMode.DISABLED && mode != LiveHardwareDispatchMode.SIMULATOR) {
            throw new IllegalArgumentException("unsupported dispatch mode: " + mode);
        }
        return mode;
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
