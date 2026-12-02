package com.voltgrid.station.api.graphql;

public record AllocateStaticLoadInput(
        String organizationId,
        String siteId,
        String stationId,
        Integer evseId,
        Integer allocatedAmps
) {
}
