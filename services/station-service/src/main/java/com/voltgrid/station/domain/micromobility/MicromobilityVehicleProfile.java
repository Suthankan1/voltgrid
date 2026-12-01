package com.voltgrid.station.domain.micromobility;

import java.time.Instant;
import java.util.Objects;

public record MicromobilityVehicleProfile(
        String id,
        String organizationId,
        String driverSubjectId,
        MicromobilityVehicleClass vehicleClass,
        String connectorType,
        Long batteryCapacityWh,
        Integer maxChargeAmps,
        String status,
        Instant createdAt,
        Instant updatedAt
) {
    public MicromobilityVehicleProfile {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(organizationId, "organizationId");
        Objects.requireNonNull(driverSubjectId, "driverSubjectId");
        Objects.requireNonNull(vehicleClass, "vehicleClass");
        Objects.requireNonNull(connectorType, "connectorType");
        Objects.requireNonNull(status, "status");
        Objects.requireNonNull(createdAt, "createdAt");
        Objects.requireNonNull(updatedAt, "updatedAt");
        if (batteryCapacityWh != null && batteryCapacityWh <= 0) {
            throw new IllegalArgumentException("batteryCapacityWh must be > 0");
        }
        if (maxChargeAmps != null && maxChargeAmps <= 0) {
            throw new IllegalArgumentException("maxChargeAmps must be > 0");
        }
    }
}
