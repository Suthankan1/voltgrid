package com.voltgrid.station.domain.command;

import java.util.UUID;

/**
 * Driver remote command evaluation result. When disposition is not ACCEPTED_FOR_DISPATCH,
 * no durable outbox / WebSocket dispatch occurs.
 */
public record DriverCommandDecision(
        DriverCommandDisposition disposition,
        LiveHardwareDispatchMode dispatchMode,
        String action,
        String stationId,
        Integer evseId,
        String idempotencyKey,
        UUID commandId,
        String detail
) {
    public boolean dispatched() {
        return disposition == DriverCommandDisposition.ACCEPTED_FOR_DISPATCH && commandId != null;
    }
}
