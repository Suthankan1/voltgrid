package com.voltgrid.station.api.graphql;

public record CreateFleetInput(
        String organizationId,
        String name
) {
}
