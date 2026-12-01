package com.voltgrid.station.api.graphql;

public record CreateDriverVehicleInput(
        String organizationId,
        String displayName,
        String connectorStandard,
        String powerType,
        Boolean makeDefault
) {
}
