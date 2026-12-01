package com.voltgrid.station.domain.history;

import java.time.Instant;
import java.util.Objects;

/**
 * Immutable driver↔session ownership captured at authorization time (DRV-06).
 * Never reassign from current vehicle/member membership.
 */
public record DriverSessionOwnership(
        String id,
        String organizationId,
        String driverSubjectId,
        String stationId,
        String transactionId,
        Instant linkedAt,
        DriverSessionLinkageSource linkageSource,
        String authorizationTokenFingerprint
) {
    public DriverSessionOwnership {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(organizationId, "organizationId");
        Objects.requireNonNull(driverSubjectId, "driverSubjectId");
        Objects.requireNonNull(stationId, "stationId");
        Objects.requireNonNull(transactionId, "transactionId");
        Objects.requireNonNull(linkedAt, "linkedAt");
        Objects.requireNonNull(linkageSource, "linkageSource");
        if (driverSubjectId.isBlank()) {
            throw new IllegalArgumentException("driverSubjectId must not be blank");
        }
    }
}
