package com.voltgrid.station.domain.load;

import java.time.Instant;
import java.util.Objects;

public record StaticLoadAllocation(
        String id,
        String organizationId,
        String siteId,
        String importLimitId,
        String stationId,
        int evseId,
        int allocatedAmps,
        Instant createdAt
) {
    public StaticLoadAllocation {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(organizationId, "organizationId");
        Objects.requireNonNull(siteId, "siteId");
        Objects.requireNonNull(importLimitId, "importLimitId");
        Objects.requireNonNull(stationId, "stationId");
        Objects.requireNonNull(createdAt, "createdAt");
        if (evseId <= 0) {
            throw new IllegalArgumentException("evseId must be > 0");
        }
        if (allocatedAmps <= 0) {
            throw new IllegalArgumentException("allocatedAmps must be > 0");
        }
    }
}
