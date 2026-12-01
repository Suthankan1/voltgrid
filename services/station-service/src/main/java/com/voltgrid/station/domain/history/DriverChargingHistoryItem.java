package com.voltgrid.station.domain.history;

import com.voltgrid.station.domain.TransactionDataStatus;
import com.voltgrid.station.domain.TransactionStatus;

import java.time.Instant;

public record DriverChargingHistoryItem(
        String organizationId,
        String stationId,
        String transactionId,
        int evseId,
        TransactionStatus lifecycleStatus,
        TransactionDataStatus completenessStatus,
        Instant startedAt,
        Instant endedAt,
        Instant linkedAt,
        DriverChargingHistoryReceiptSummary receipt,
        String supportReference,
        boolean exportAllowed
) {
}
