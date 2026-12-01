package com.voltgrid.station.domain.fleet;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;

/**
 * Readiness only with telemetry. Missing SoC stays MISSING — never invent readiness %.
 */
public record VehicleReadinessSnapshot(
        String fleetId,
        String vehicleId,
        VehicleReadinessFreshness freshness,
        BigDecimal stateOfChargePercent,
        Instant observedAt,
        String note
) {
    public VehicleReadinessSnapshot {
        Objects.requireNonNull(fleetId, "fleetId");
        Objects.requireNonNull(vehicleId, "vehicleId");
        Objects.requireNonNull(freshness, "freshness");
        if (freshness == VehicleReadinessFreshness.MISSING) {
            if (stateOfChargePercent != null) {
                throw new IllegalArgumentException("SoC must be null when MISSING");
            }
        } else if (stateOfChargePercent == null) {
            throw new IllegalArgumentException("SoC required when freshness is not MISSING");
        }
    }
}
