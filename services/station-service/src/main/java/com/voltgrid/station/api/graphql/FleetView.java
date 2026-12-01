package com.voltgrid.station.api.graphql;

import com.voltgrid.station.domain.fleet.Fleet;

public record FleetView(
        String id,
        String organizationId,
        String name,
        String status,
        String createdAt,
        String updatedAt
) {
    public static FleetView from(Fleet fleet) {
        return new FleetView(
                fleet.id(),
                fleet.organizationId(),
                fleet.name(),
                fleet.status().name(),
                fleet.createdAt().toString(),
                fleet.updatedAt().toString()
        );
    }
}
