package com.voltgrid.station.domain.fleet;

import java.time.Instant;
import java.util.Objects;

public record FleetReimbursementPolicy(
        String id,
        String organizationId,
        String fleetId,
        int version,
        ReimbursementChargingType chargingType,
        String currency,
        long rateMinorPerKwh,
        String status,
        Instant effectiveFrom,
        Instant effectiveTo,
        Instant createdAt
) {
    public FleetReimbursementPolicy {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(organizationId, "organizationId");
        Objects.requireNonNull(fleetId, "fleetId");
        Objects.requireNonNull(chargingType, "chargingType");
        Objects.requireNonNull(currency, "currency");
        Objects.requireNonNull(status, "status");
        Objects.requireNonNull(effectiveFrom, "effectiveFrom");
        Objects.requireNonNull(createdAt, "createdAt");
        if (version < 1) {
            throw new IllegalArgumentException("version must be >= 1");
        }
        if (rateMinorPerKwh < 0) {
            throw new IllegalArgumentException("rateMinorPerKwh must be >= 0");
        }
        if (effectiveTo != null && !effectiveTo.isAfter(effectiveFrom)) {
            throw new IllegalArgumentException("effectiveTo must be after effectiveFrom");
        }
    }

    public boolean covers(Instant at) {
        if (at.isBefore(effectiveFrom)) {
            return false;
        }
        return effectiveTo == null || at.isBefore(effectiveTo);
    }

    public String snapshot() {
        return "policy=" + id
                + ";version=" + version
                + ";type=" + chargingType
                + ";rateMinorPerKwh=" + rateMinorPerKwh
                + ";currency=" + currency;
    }
}
