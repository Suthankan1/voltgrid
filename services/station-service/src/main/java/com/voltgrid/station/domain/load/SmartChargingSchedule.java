package com.voltgrid.station.domain.load;

import java.time.Instant;
import java.util.Objects;

public record SmartChargingSchedule(
        String id,
        String organizationId,
        String siteId,
        String stationId,
        int evseId,
        String vehicleId,
        Instant departureAt,
        long energyNeedWh,
        int siteLimitAmps,
        int plannedAmps,
        SmartChargingScheduleStatus status,
        String feasibilityNote,
        boolean readinessGuaranteed,
        int version,
        Instant createdAt,
        Instant updatedAt
) {
    public SmartChargingSchedule {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(organizationId, "organizationId");
        Objects.requireNonNull(siteId, "siteId");
        Objects.requireNonNull(stationId, "stationId");
        Objects.requireNonNull(departureAt, "departureAt");
        Objects.requireNonNull(status, "status");
        Objects.requireNonNull(feasibilityNote, "feasibilityNote");
        Objects.requireNonNull(createdAt, "createdAt");
        Objects.requireNonNull(updatedAt, "updatedAt");
        if (evseId <= 0 || energyNeedWh <= 0 || siteLimitAmps <= 0 || plannedAmps <= 0) {
            throw new IllegalArgumentException("invalid schedule numeric fields");
        }
        if (plannedAmps > siteLimitAmps) {
            throw new IllegalArgumentException("plannedAmps must not exceed siteLimitAmps");
        }
        if (readinessGuaranteed) {
            throw new IllegalArgumentException("readiness must never be guaranteed in this foundation");
        }
        if (version < 1) {
            throw new IllegalArgumentException("version must be >= 1");
        }
    }
}
