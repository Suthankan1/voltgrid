package com.voltgrid.station.api.graphql;

public record PlanSolarBessOptimizationInput(
        String organizationId,
        String snapshotId,
        Integer desiredBatteryPowerWatts,
        Integer siteDemandWatts
) {
}
