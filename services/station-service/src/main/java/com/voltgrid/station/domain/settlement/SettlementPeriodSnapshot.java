package com.voltgrid.station.domain.settlement;

import java.time.Instant;
import java.util.Objects;

public record SettlementPeriodSnapshot(
        String id,
        String organizationId,
        SettlementScopeType scopeType,
        String scopeId,
        Instant periodStart,
        Instant periodEnd,
        String currency,
        long grossMinor,
        long refundMinor,
        long feeMinor,
        long netMinor,
        int sourceEntryCount,
        int missingSourceCount,
        SettlementSnapshotStatus status,
        Instant createdAt,
        Instant closedAt
) {
    public SettlementPeriodSnapshot {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(organizationId, "organizationId");
        Objects.requireNonNull(scopeType, "scopeType");
        Objects.requireNonNull(periodStart, "periodStart");
        Objects.requireNonNull(periodEnd, "periodEnd");
        Objects.requireNonNull(currency, "currency");
        Objects.requireNonNull(status, "status");
        Objects.requireNonNull(createdAt, "createdAt");
        if (!periodEnd.isAfter(periodStart)) {
            throw new IllegalArgumentException("periodEnd must be after periodStart");
        }
        if (netMinor != grossMinor - refundMinor - feeMinor) {
            throw new IllegalArgumentException("netMinor must equal gross - refund - fee");
        }
        if (status == SettlementSnapshotStatus.CLOSED && closedAt == null) {
            throw new IllegalArgumentException("closedAt required when CLOSED");
        }
    }
}
