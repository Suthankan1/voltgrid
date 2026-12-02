package com.voltgrid.station.api.graphql;

public record RegisterMicromobilityEvseCapabilityInput(
        String organizationId,
        String stationId,
        Integer evseId,
        String supportedVehicleClass,
        String connectorType,
        Boolean supportsCharging,
        String capabilitySource,
        String verifiedAt
) {
}
