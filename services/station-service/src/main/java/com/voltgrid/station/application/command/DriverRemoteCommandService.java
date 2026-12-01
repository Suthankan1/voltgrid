package com.voltgrid.station.application.command;

import com.voltgrid.station.application.StationConnectorReader;
import com.voltgrid.station.application.freshness.ConnectorStatusFreshnessEvaluator;
import com.voltgrid.station.domain.StationConnector;
import com.voltgrid.station.domain.command.DriverCommandDecision;
import com.voltgrid.station.domain.command.DriverCommandDisposition;
import com.voltgrid.station.domain.command.LiveHardwareDispatchMode;
import com.voltgrid.station.domain.freshness.StatusFreshness;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Objects;

/**
 * DRV-04 driver remote start/stop foundation.
 * Validates QR/manual target, ownership markers, capability, and freshness, but never dispatches
 * live hardware while {@link LiveHardwareDispatchMode#DISABLED}.
 * Does not call {@link RemoteStationCommandService} / durable outbox in this mode.
 */
@Service
public class DriverRemoteCommandService {

    public static final LiveHardwareDispatchMode DISPATCH_MODE = LiveHardwareDispatchMode.DISABLED;

    private final ConnectorCommandCapabilityGate capabilityGate;
    private final StationConnectorReader connectorReader;
    private final ConnectorStatusFreshnessEvaluator freshnessEvaluator;
    private final Clock clock;

    public DriverRemoteCommandService(
            ConnectorCommandCapabilityGate capabilityGate,
            StationConnectorReader connectorReader,
            ConnectorStatusFreshnessEvaluator freshnessEvaluator,
            Clock clock
    ) {
        this.capabilityGate = capabilityGate;
        this.connectorReader = connectorReader;
        this.freshnessEvaluator = freshnessEvaluator;
        this.clock = clock;
    }

    public LiveHardwareDispatchMode dispatchMode() {
        return DISPATCH_MODE;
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

        // Live hardware remains disabled: never enqueue OCPP outbox / WebSocket CALL.
        return deny(
                DriverCommandDisposition.DENIED_LIVE_HARDWARE_DISABLED,
                ConnectorCommandCapabilityGate.ACTION_REQUEST_START,
                stationId,
                evseId,
                idempotencyKey,
                "live hardware dispatch mode is DISABLED"
        );
    }

    public DriverCommandDecision requestStop(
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

        return deny(
                DriverCommandDisposition.DENIED_LIVE_HARDWARE_DISABLED,
                ConnectorCommandCapabilityGate.ACTION_REQUEST_STOP,
                stationId,
                null,
                idempotencyKey,
                "live hardware dispatch mode is DISABLED; session=" + ownedSessionTransactionId
        );
    }

    private StationConnector findConnector(String stationId, int evseId) {
        List<StationConnector> connectors = connectorReader.findByStationId(stationId);
        return connectors.stream()
                .filter(connector -> connector.evseId() == evseId)
                .findFirst()
                .orElse(null);
    }

    private static DriverCommandDecision deny(
            DriverCommandDisposition disposition,
            String action,
            String stationId,
            Integer evseId,
            String idempotencyKey,
            String detail
    ) {
        return new DriverCommandDecision(
                disposition,
                DISPATCH_MODE,
                action,
                stationId,
                evseId,
                idempotencyKey,
                null,
                Objects.requireNonNullElse(detail, disposition.name())
        );
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
