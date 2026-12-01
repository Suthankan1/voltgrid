package com.voltgrid.station.api.graphql;

import com.voltgrid.station.domain.settlement.SettlementPeriodSnapshot;
import com.voltgrid.station.domain.settlement.SettlementScopeType;
import com.voltgrid.station.domain.settlement.SettlementSnapshotStatus;

public record SettlementPeriodSnapshotView(
        String id,
        String organizationId,
        SettlementScopeType scopeType,
        String scopeId,
        String periodStart,
        String periodEnd,
        String currency,
        int grossMinor,
        int refundMinor,
        int feeMinor,
        int netMinor,
        int sourceEntryCount,
        int missingSourceCount,
        SettlementSnapshotStatus status,
        String createdAt,
        String closedAt
) {
    public static SettlementPeriodSnapshotView from(SettlementPeriodSnapshot snapshot) {
        return new SettlementPeriodSnapshotView(
                snapshot.id(),
                snapshot.organizationId(),
                snapshot.scopeType(),
                snapshot.scopeId(),
                snapshot.periodStart().toString(),
                snapshot.periodEnd().toString(),
                snapshot.currency(),
                Math.toIntExact(snapshot.grossMinor()),
                Math.toIntExact(snapshot.refundMinor()),
                Math.toIntExact(snapshot.feeMinor()),
                Math.toIntExact(snapshot.netMinor()),
                snapshot.sourceEntryCount(),
                snapshot.missingSourceCount(),
                snapshot.status(),
                snapshot.createdAt().toString(),
                snapshot.closedAt() == null ? null : snapshot.closedAt().toString()
        );
    }
}
