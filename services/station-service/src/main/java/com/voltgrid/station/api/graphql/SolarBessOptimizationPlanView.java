package com.voltgrid.station.api.graphql;

import com.voltgrid.station.domain.load.SolarBessOptimizationPlan;
import com.voltgrid.station.domain.load.SolarBessPlanStatus;

public record SolarBessOptimizationPlanView(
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
        String createdAt,
        String updatedAt
) {
    public static SolarBessOptimizationPlanView from(SolarBessOptimizationPlan plan) {
        return new SolarBessOptimizationPlanView(
                plan.id(),
                plan.organizationId(),
                plan.siteId(),
                plan.snapshotId(),
                plan.status(),
                plan.targetBatteryPowerWatts(),
                plan.expectedGridImportWatts(),
                plan.respectsBatteryBounds(),
                plan.respectsInverterLimits(),
                plan.respectsGridImportCap(),
                plan.liveDispatchAuthorized(),
                plan.rationale(),
                plan.version(),
                plan.createdAt().toString(),
                plan.updatedAt().toString()
        );
    }
}
