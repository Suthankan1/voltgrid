package com.voltgrid.station.api.graphql;

public record OverrideSmartChargingScheduleInput(
        String organizationId,
        String scheduleId,
        Integer newAmps
) {
}
