package com.voltgrid.station.api.graphql;

public record PlanSmartChargingScheduleInput(
        String organizationId,
        String siteId,
        String stationId,
        Integer evseId,
        String vehicleId,
        String departureAt,
        Integer energyNeedWh,
        Integer siteLimitAmps,
        Integer requestedAmps,
        Boolean socKnown
) {
}
