package com.voltgrid.station.api.graphql;

public record EvaluateEvseCompatibilityInput(
        String organizationId,
        String vehicleId,
        String evseConnectorStandard,
        String evsePowerType
) {
}
