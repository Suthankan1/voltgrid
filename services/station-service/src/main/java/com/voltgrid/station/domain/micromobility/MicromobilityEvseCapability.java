package com.voltgrid.station.domain.micromobility;

import java.time.Instant;
import java.util.Objects;

public record MicromobilityEvseCapability(
        String id,
        String organizationId,
        String stationId,
        int evseId,
        MicromobilityVehicleClass supportedVehicleClass,
        String connectorType,
        boolean supportsCharging,
        boolean supportsBatterySwap,
        String capabilitySource,
        Instant verifiedAt,
        String status,
        Instant createdAt
) {
    public MicromobilityEvseCapability {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(organizationId, "organizationId");
        Objects.requireNonNull(stationId, "stationId");
        Objects.requireNonNull(supportedVehicleClass, "supportedVehicleClass");
        Objects.requireNonNull(connectorType, "connectorType");
        Objects.requireNonNull(capabilitySource, "capabilitySource");
        Objects.requireNonNull(status, "status");
        Objects.requireNonNull(createdAt, "createdAt");
        if (evseId <= 0) {
            throw new IllegalArgumentException("evseId must be > 0");
        }
        if (supportsBatterySwap) {
            throw new IllegalArgumentException("battery swap must stay disabled in this foundation");
        }
    }
}
