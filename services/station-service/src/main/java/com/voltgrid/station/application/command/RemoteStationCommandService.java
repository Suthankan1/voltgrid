package com.voltgrid.station.application.command;

import com.voltgrid.station.application.StationCommandService;
import com.voltgrid.station.domain.StationCommand;
import org.springframework.stereotype.Service;

/**
 * Product remote-ops entrypoint (OPS-01). Capability-gates start/stop before durable dispatch.
 * Existing OCPP/simulator callers continue to use {@link StationCommandService} directly.
 */
@Service
public class RemoteStationCommandService {

    private final ConnectorCommandCapabilityGate capabilityGate;
    private final StationCommandService commandService;

    public RemoteStationCommandService(
            ConnectorCommandCapabilityGate capabilityGate,
            StationCommandService commandService
    ) {
        this.capabilityGate = capabilityGate;
        this.commandService = commandService;
    }

    public StationCommand requestStartTransaction(
            String stationId,
            int evseId,
            String idToken,
            String remoteStartId,
            String idempotencyKey
    ) {
        capabilityGate.assertAllowed(stationId, evseId, ConnectorCommandCapabilityGate.ACTION_REQUEST_START);
        return commandService.requestStartTransaction(
                stationId, evseId, idToken, remoteStartId, idempotencyKey
        );
    }

    public StationCommand requestDriverStartTransaction(
            String stationId, int evseId, String driverSubjectId, String idempotencyKey
    ) {
        capabilityGate.assertAllowed(stationId, evseId, ConnectorCommandCapabilityGate.ACTION_REQUEST_START);
        return commandService.requestDriverStartTransaction(stationId, evseId, driverSubjectId, idempotencyKey);
    }

    public StationCommand requestStopTransaction(
            String stationId,
            String transactionId,
            String idempotencyKey
    ) {
        capabilityGate.assertAllowed(stationId, null, ConnectorCommandCapabilityGate.ACTION_REQUEST_STOP);
        return commandService.requestStopTransaction(stationId, transactionId, idempotencyKey);
    }
}
