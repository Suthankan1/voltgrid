package com.voltgrid.station.domain.fleet;

import java.time.Instant;
import java.util.Objects;

public record FleetAllowanceRule(
        String id,
        String organizationId,
        String fleetId,
        int version,
        String currency,
        String periodTimezone,
        Instant periodStart,
        Instant periodEnd,
        long budgetMinor,
        AllowanceScopeType scopeType,
        String scopeId,
        AllowanceRuleStatus status,
        Instant createdAt
) {
    public FleetAllowanceRule {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(organizationId, "organizationId");
        Objects.requireNonNull(fleetId, "fleetId");
        Objects.requireNonNull(currency, "currency");
        Objects.requireNonNull(periodTimezone, "periodTimezone");
        Objects.requireNonNull(periodStart, "periodStart");
        Objects.requireNonNull(periodEnd, "periodEnd");
        Objects.requireNonNull(scopeType, "scopeType");
        Objects.requireNonNull(status, "status");
        Objects.requireNonNull(createdAt, "createdAt");
        if (version < 1) {
            throw new IllegalArgumentException("version must be >= 1");
        }
        if (budgetMinor < 0) {
            throw new IllegalArgumentException("budgetMinor must be >= 0");
        }
        if (!periodEnd.isAfter(periodStart)) {
            throw new IllegalArgumentException("periodEnd must be after periodStart");
        }
        if (scopeType == AllowanceScopeType.FLEET && scopeId != null) {
            throw new IllegalArgumentException("FLEET scope must not set scopeId");
        }
        if (scopeType != AllowanceScopeType.FLEET && (scopeId == null || scopeId.isBlank())) {
            throw new IllegalArgumentException("scopeId required for DRIVER/VEHICLE");
        }
    }

    public boolean covers(Instant instant) {
        return !instant.isBefore(periodStart) && instant.isBefore(periodEnd);
    }
}
