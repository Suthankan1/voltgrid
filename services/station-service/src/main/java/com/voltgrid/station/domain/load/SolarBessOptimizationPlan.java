package com.voltgrid.station.domain.load;

import java.time.Instant;
import java.util.Objects;

/** Shadow-only solar/BESS optimization plan for ENR-03. */
public record SolarBessOptimizationPlan(
        String id,
        String organizationId,
        String siteId,
        String snapshotId,
        SolarBessPlanStatus status,
        int targetBatteryPowerWatts,
        int expectedGridImportWatts,
        boolean respectsBatteryBounds,
        boolean respectsInverterLimits,
        boolean respectsGridImportCap,
        boolean liveDispatchAuthorized,
        String rationale,
        int version,
        Instant createdAt,
        Instant updatedAt
) {
    public SolarBessOptimizationPlan {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(organizationId, "organizationId");
        Objects.requireNonNull(siteId, "siteId");
        Objects.requireNonNull(snapshotId, "snapshotId");
        Objects.requireNonNull(status, "status");
        Objects.requireNonNull(rationale, "rationale");
        Objects.requireNonNull(createdAt, "createdAt");
        Objects.requireNonNull(updatedAt, "updatedAt");
        if (liveDispatchAuthorized) {
            throw new IllegalArgumentException("live dispatch must stay unauthorized in this foundation");
        }
        if (version < 1) {
            throw new IllegalArgumentException("version must be >= 1");
        }
        if (rationale.isBlank()) {
            throw new IllegalArgumentException("rationale must not be blank");
        }
        if (expectedGridImportWatts < 0) {
            throw new IllegalArgumentException("expectedGridImportWatts must be >= 0");
        }
    }
}
