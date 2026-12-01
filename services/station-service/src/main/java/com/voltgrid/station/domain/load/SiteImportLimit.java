package com.voltgrid.station.domain.load;

import java.time.Instant;
import java.util.Objects;

public record SiteImportLimit(
        String id,
        String organizationId,
        String siteId,
        int version,
        int limitAmps,
        int phaseCount,
        String source,
        String approvedBy,
        Instant effectiveFrom,
        Instant effectiveTo,
        String status,
        Instant createdAt
) {
    public SiteImportLimit {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(organizationId, "organizationId");
        Objects.requireNonNull(siteId, "siteId");
        Objects.requireNonNull(source, "source");
        Objects.requireNonNull(approvedBy, "approvedBy");
        Objects.requireNonNull(effectiveFrom, "effectiveFrom");
        Objects.requireNonNull(status, "status");
        Objects.requireNonNull(createdAt, "createdAt");
        if (version < 1) {
            throw new IllegalArgumentException("version must be >= 1");
        }
        if (limitAmps <= 0) {
            throw new IllegalArgumentException("limitAmps must be > 0");
        }
        if (phaseCount != 1 && phaseCount != 3) {
            throw new IllegalArgumentException("phaseCount must be 1 or 3");
        }
        if (effectiveTo != null && !effectiveTo.isAfter(effectiveFrom)) {
            throw new IllegalArgumentException("effectiveTo must be after effectiveFrom");
        }
    }

    public boolean covers(Instant at) {
        if (at.isBefore(effectiveFrom)) {
            return false;
        }
        return effectiveTo == null || at.isBefore(effectiveTo);
    }
}
