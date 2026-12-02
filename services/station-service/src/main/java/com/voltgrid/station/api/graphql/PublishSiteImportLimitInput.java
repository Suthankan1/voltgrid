package com.voltgrid.station.api.graphql;

public record PublishSiteImportLimitInput(
        String organizationId,
        String siteId,
        Integer limitAmps,
        Integer phaseCount,
        String source,
        String approvedBy,
        String effectiveFrom
) {
}
