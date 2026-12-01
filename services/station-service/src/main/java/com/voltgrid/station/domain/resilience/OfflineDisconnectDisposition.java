package com.voltgrid.station.domain.resilience;

/**
 * Fail-safe decisions for station disconnect / low connectivity (OPS-05).
 */
public record OfflineDisconnectDisposition(
        boolean markPendingCommandUncertain,
        boolean queueReconciliationCandidate,
        boolean allowRemoteCommandDispatch,
        boolean allowUniversalOfflineStart,
        DisconnectBillingPosture billingPosture,
        String detail
) {
}
