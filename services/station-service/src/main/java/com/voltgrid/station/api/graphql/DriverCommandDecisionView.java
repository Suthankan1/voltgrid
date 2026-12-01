package com.voltgrid.station.api.graphql;

import com.voltgrid.station.domain.command.DriverCommandDecision;

public record DriverCommandDecisionView(
        String disposition,
        String dispatchMode,
        String action,
        String stationId,
        Integer evseId,
        String idempotencyKey,
        String commandId,
        String detail,
        boolean dispatched
) {
    public static DriverCommandDecisionView from(DriverCommandDecision decision) {
        return new DriverCommandDecisionView(
                decision.disposition().name(),
                decision.dispatchMode().name(),
                decision.action(),
                decision.stationId(),
                decision.evseId(),
                decision.idempotencyKey(),
                decision.commandId() == null ? null : decision.commandId().toString(),
                decision.detail(),
                decision.dispatched()
        );
    }
}
