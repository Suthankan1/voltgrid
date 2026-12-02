package com.voltgrid.station.api.graphql;

import com.voltgrid.station.domain.micromobility.MicromobilityEvseCapability;
import com.voltgrid.station.domain.micromobility.MicromobilityVehicleClass;

public record MicromobilityEvseCapabilityView(
        String id,
        String organizationId,
        String stationId,
        int evseId,
        MicromobilityVehicleClass supportedVehicleClass,
        String connectorType,
        boolean supportsCharging,
        boolean supportsBatterySwap,
        String capabilitySource,
        String verifiedAt,
        String status,
        String createdAt
) {
    public static MicromobilityEvseCapabilityView from(MicromobilityEvseCapability capability) {
        return new MicromobilityEvseCapabilityView(
                capability.id(),
                capability.organizationId(),
                capability.stationId(),
                capability.evseId(),
                capability.supportedVehicleClass(),
                capability.connectorType(),
                capability.supportsCharging(),
                capability.supportsBatterySwap(),
                capability.capabilitySource(),
                capability.verifiedAt() == null ? null : capability.verifiedAt().toString(),
                capability.status(),
                capability.createdAt().toString()
        );
    }
}
