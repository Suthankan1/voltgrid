package com.voltgrid.station.api.graphql;

public record ActivatePlugAndChargeProductionInput(
        String organizationId,
        String certificateId
) {
}
