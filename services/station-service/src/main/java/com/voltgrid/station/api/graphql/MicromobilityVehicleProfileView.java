package com.voltgrid.station.api.graphql;

import com.voltgrid.station.domain.micromobility.MicromobilityVehicleClass;
import com.voltgrid.station.domain.micromobility.MicromobilityVehicleProfile;

public record MicromobilityVehicleProfileView(
        String id,
        String organizationId,
        String driverSubjectId,
        MicromobilityVehicleClass vehicleClass,
        String connectorType,
        Integer batteryCapacityWh,
        Integer maxChargeAmps,
        String status,
        String createdAt,
        String updatedAt
) {
    public static MicromobilityVehicleProfileView from(MicromobilityVehicleProfile profile) {
        return new MicromobilityVehicleProfileView(
                profile.id(),
                profile.organizationId(),
                profile.driverSubjectId(),
                profile.vehicleClass(),
                profile.connectorType(),
                profile.batteryCapacityWh() == null ? null : Math.toIntExact(profile.batteryCapacityWh()),
                profile.maxChargeAmps(),
                profile.status(),
                profile.createdAt().toString(),
                profile.updatedAt().toString()
        );
    }
}
