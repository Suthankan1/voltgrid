package com.voltgrid.station.domain.fleet;

import java.time.Instant;
import java.util.Objects;

public record Fleet(
        String id,
        String organizationId,
        String name,
        FleetStatus status,
        Instant createdAt,
        Instant updatedAt
) {
    public Fleet {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(organizationId, "organizationId");
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(status, "status");
        Objects.requireNonNull(createdAt, "createdAt");
        Objects.requireNonNull(updatedAt, "updatedAt");
    }
}
