package com.voltgrid.station.api.graphql;

import com.voltgrid.station.domain.load.SiteSolarBessSnapshot;
import com.voltgrid.station.domain.load.TelemetryFreshness;

public record SiteSolarBessSnapshotView(
        String id,
        String organizationId,
        String siteId,
        String observedAt,
        Integer meterImportWatts,
        Integer pvGenerationWatts,
        Integer batteryPowerWatts,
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
        String createdAt
) {
    public static SiteSolarBessSnapshotView from(SiteSolarBessSnapshot snapshot) {
        return new SiteSolarBessSnapshotView(
                snapshot.id(),
                snapshot.organizationId(),
                snapshot.siteId(),
                snapshot.observedAt().toString(),
                snapshot.meterImportWatts() == null ? null : Math.toIntExact(snapshot.meterImportWatts()),
                snapshot.pvGenerationWatts() == null ? null : Math.toIntExact(snapshot.pvGenerationWatts()),
                snapshot.batteryPowerWatts() == null ? null : Math.toIntExact(snapshot.batteryPowerWatts()),
                snapshot.batterySocPercent(),
                snapshot.batteryMinSocPercent(),
                snapshot.batteryMaxSocPercent(),
                snapshot.inverterMaxChargeWatts(),
                snapshot.inverterMaxDischargeWatts(),
                snapshot.gridImportCapWatts(),
                snapshot.meterFreshness(),
                snapshot.pvFreshness(),
                snapshot.batteryFreshness(),
                snapshot.safeFallbackActive(),
                snapshot.note(),
                snapshot.createdAt().toString()
        );
    }
}
