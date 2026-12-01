package com.voltgrid.station.domain.waitlist;

import java.time.Instant;
import java.util.Objects;

public record WaitlistEntry(
        String id,
        String organizationId,
        String driverSubjectId,
        String stationId,
        int evseId,
        int position,
        WaitlistStatus status,
        Instant expiresAt,
        Integer etaSeconds,
        int etaSampleSize,
        boolean etaUncertain,
        Instant createdAt,
        Instant updatedAt
) {
    public WaitlistEntry {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(organizationId, "organizationId");
        Objects.requireNonNull(driverSubjectId, "driverSubjectId");
        Objects.requireNonNull(stationId, "stationId");
        Objects.requireNonNull(status, "status");
        Objects.requireNonNull(expiresAt, "expiresAt");
        Objects.requireNonNull(createdAt, "createdAt");
        Objects.requireNonNull(updatedAt, "updatedAt");
        if (evseId <= 0 || position < 1 || etaSampleSize < 0) {
            throw new IllegalArgumentException("invalid waitlist fields");
        }
        if (etaSeconds != null && etaSeconds < 0) {
            throw new IllegalArgumentException("etaSeconds must be >= 0");
        }
    }
}
