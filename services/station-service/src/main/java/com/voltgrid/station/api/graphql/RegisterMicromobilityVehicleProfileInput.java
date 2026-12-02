package com.voltgrid.station.api.graphql;

public record RegisterMicromobilityVehicleProfileInput(
        String organizationId,
        String driverSubjectId,
        String vehicleClass,
        String connectorType,
        Long batteryCapacityWh,
        Integer maxChargeAmps
) {
}
