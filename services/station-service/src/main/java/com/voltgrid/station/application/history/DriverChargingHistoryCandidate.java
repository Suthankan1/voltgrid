package com.voltgrid.station.application.history;

import com.voltgrid.station.domain.ChargingTransaction;
import com.voltgrid.station.domain.TransactionDataStatus;
import com.voltgrid.station.domain.history.DriverSessionOwnership;
import com.voltgrid.station.domain.receipt.SessionReceipt;

/**
 * Joined ownership + session (+ optional issued receipt) for in-memory / unit history projection.
 */
public record DriverChargingHistoryCandidate(
        DriverSessionOwnership ownership,
        ChargingTransaction transaction,
        TransactionDataStatus completenessStatus,
        SessionReceipt issuedReceipt
) {
}
