package com.voltgrid.station.api.graphql;

public record LicensedGatewayIntentIdInput(
        String organizationId,
        String intentId
) {
}
