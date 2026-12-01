package com.voltgrid.station.domain.load;

import java.time.Instant;
import java.util.Objects;

/**
 * Verified site meter / PV / BESS reading for ENR-03.
 * Negative battery power = discharging; positive = charging.
 */
public record SiteSolarBessSnapshot(
        String id,
        String organizationId,
        String siteId,
        Instant observedAt,
        Long meterImportWatts,
        Long pvGenerationWatts,
        Long batteryPowerWatts,
        Integer batterySocPercent,
        Integer batteryMinSocPercent,
        Integer batteryMaxSocPercent,
        Integer inverterMaxChargeWatts,
        Integer inverterMaxDischargeWatts,
        Integer gridImportCapWatts,
        TelemetryFreshness meterFreshness,
        TelemetryFreshness pvFreshness,
        TelemetryFreshness batteryFreshness,
        boolean safeFallbackActive,
        String note,
        Instant createdAt
) {
    public SiteSolarBessSnapshot {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(organizationId, "organizationId");
        Objects.requireNonNull(siteId, "siteId");
        Objects.requireNonNull(observedAt, "observedAt");
        Objects.requireNonNull(meterFreshness, "meterFreshness");
        Objects.requireNonNull(pvFreshness, "pvFreshness");
        Objects.requireNonNull(batteryFreshness, "batteryFreshness");
        Objects.requireNonNull(note, "note");
        Objects.requireNonNull(createdAt, "createdAt");
        if (batterySocPercent != null && (batterySocPercent < 0 || batterySocPercent > 100)) {
            throw new IllegalArgumentException("batterySocPercent must be 0..100");
        }
        if (batteryMinSocPercent != null && (batteryMinSocPercent < 0 || batteryMinSocPercent > 100)) {
            throw new IllegalArgumentException("batteryMinSocPercent must be 0..100");
        }
        if (batteryMaxSocPercent != null && (batteryMaxSocPercent < 0 || batteryMaxSocPercent > 100)) {
            throw new IllegalArgumentException("batteryMaxSocPercent must be 0..100");
        }
        if (batteryMinSocPercent != null && batteryMaxSocPercent != null
                && batteryMinSocPercent > batteryMaxSocPercent) {
            throw new IllegalArgumentException("batteryMinSocPercent must be <= batteryMaxSocPercent");
        }
        if (inverterMaxChargeWatts != null && inverterMaxChargeWatts < 0) {
            throw new IllegalArgumentException("inverterMaxChargeWatts must be >= 0");
        }
        if (inverterMaxDischargeWatts != null && inverterMaxDischargeWatts < 0) {
            throw new IllegalArgumentException("inverterMaxDischargeWatts must be >= 0");
        }
        if (gridImportCapWatts != null && gridImportCapWatts < 0) {
            throw new IllegalArgumentException("gridImportCapWatts must be >= 0");
        }
        if (note.isBlank()) {
            throw new IllegalArgumentException("note must not be blank");
        }
    }

    public boolean telemetryCompleteAndFresh() {
        return meterFreshness == TelemetryFreshness.FRESH
                && pvFreshness == TelemetryFreshness.FRESH
                && batteryFreshness == TelemetryFreshness.FRESH;
    }
}
