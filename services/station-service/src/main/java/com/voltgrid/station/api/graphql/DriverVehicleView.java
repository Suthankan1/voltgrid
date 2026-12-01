package com.voltgrid.station.api.graphql;

import com.voltgrid.station.domain.vehicle.DriverVehicle;

public record DriverVehicleView(
        String id,
        String organizationId,
        String driverSubjectId,
        String displayName,
        String connectorStandard,
        String powerType,
        String catalogueEntryId,
        String attributeSource,
        boolean isDefault,
        String status,
        String createdAt,
        String updatedAt
) {
    public static DriverVehicleView from(DriverVehicle vehicle) {
        return new DriverVehicleView(
                vehicle.id(),
                vehicle.organizationId(),
                vehicle.driverSubjectId(),
                vehicle.displayName(),
                vehicle.connectorStandard(),
                vehicle.powerType() != null ? vehicle.powerType().name() : null,
                vehicle.catalogueEntryId(),
                vehicle.attributeSource().name(),
                vehicle.isDefault(),
                vehicle.status().name(),
                vehicle.createdAt().toString(),
                vehicle.updatedAt().toString()
        );
    }
}
