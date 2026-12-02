package com.voltgrid.station.api.graphql;

public record IngestSolarBessTelemetryInput(
        String organizationId,
        String siteId,
        String observedAt,
        Long meterImportWatts,
        Long pvGenerationWatts,
        Long batteryPowerWatts,
        Integer batterySocPercent,
        Integer batteryMinSocPercent,
        Integer batteryMaxSocPercent,
        Integer inverterMaxChargeWatts,
        Integer inverterMaxDischargeWatts,
        Integer gridImportCapWatts,
        Boolean siteOutage
) {
}
