package com.voltgrid.station.api.graphql;

import com.voltgrid.station.domain.load.SmartChargingSchedule;
import com.voltgrid.station.domain.load.SmartChargingScheduleStatus;

public record SmartChargingScheduleView(
        String id,
        String organizationId,
        String siteId,
        String stationId,
        int evseId,
        String vehicleId,
        String departureAt,
        int energyNeedWh,
        int siteLimitAmps,
        int plannedAmps,
        SmartChargingScheduleStatus status,
        String feasibilityNote,
        boolean readinessGuaranteed,
        int version,
        String createdAt,
        String updatedAt
) {
    public static SmartChargingScheduleView from(SmartChargingSchedule schedule) {
        return new SmartChargingScheduleView(
                schedule.id(),
                schedule.organizationId(),
                schedule.siteId(),
                schedule.stationId(),
                schedule.evseId(),
                schedule.vehicleId(),
                schedule.departureAt().toString(),
                Math.toIntExact(schedule.energyNeedWh()),
                schedule.siteLimitAmps(),
                schedule.plannedAmps(),
                schedule.status(),
                schedule.feasibilityNote(),
                schedule.readinessGuaranteed(),
                schedule.version(),
                schedule.createdAt().toString(),
                schedule.updatedAt().toString()
        );
    }
}
