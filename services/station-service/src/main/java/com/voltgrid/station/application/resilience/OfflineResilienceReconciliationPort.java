package com.voltgrid.station.application.resilience;

/**
 * Port for opening PAY-06 reconciliation candidates after uncertain disconnects.
 * Implementations must not invent settled balances.
 */
public interface OfflineResilienceReconciliationPort {

    void openIncompleteSessionCandidate(
            String organizationId,
            String stationId,
            String transactionId,
            String details
    );
}
