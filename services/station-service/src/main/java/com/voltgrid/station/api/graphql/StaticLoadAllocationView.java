package com.voltgrid.station.api.graphql;

import com.voltgrid.station.domain.load.StaticLoadAllocation;

public record StaticLoadAllocationView(
        String id,
        String organizationId,
        String siteId,
        String importLimitId,
        String stationId,
        int evseId,
        int allocatedAmps,
        String createdAt
) {
    public static StaticLoadAllocationView from(StaticLoadAllocation allocation) {
        return new StaticLoadAllocationView(
                allocation.id(),
                allocation.organizationId(),
                allocation.siteId(),
                allocation.importLimitId(),
                allocation.stationId(),
                allocation.evseId(),
                allocation.allocatedAmps(),
                allocation.createdAt().toString()
        );
    }
}
