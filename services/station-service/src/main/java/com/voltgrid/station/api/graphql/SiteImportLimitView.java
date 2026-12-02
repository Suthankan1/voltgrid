package com.voltgrid.station.api.graphql;

import com.voltgrid.station.domain.load.SiteImportLimit;

public record SiteImportLimitView(
        String id,
        String organizationId,
        String siteId,
        int version,
        int limitAmps,
        int phaseCount,
        String source,
        String approvedBy,
        String effectiveFrom,
        String effectiveTo,
        String status,
        String createdAt
) {
    public static SiteImportLimitView from(SiteImportLimit limit) {
        return new SiteImportLimitView(
                limit.id(),
                limit.organizationId(),
                limit.siteId(),
                limit.version(),
                limit.limitAmps(),
                limit.phaseCount(),
                limit.source(),
                limit.approvedBy(),
                limit.effectiveFrom().toString(),
                limit.effectiveTo() == null ? null : limit.effectiveTo().toString(),
                limit.status(),
                limit.createdAt().toString()
        );
    }
}
