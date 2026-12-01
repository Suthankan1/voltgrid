package com.voltgrid.station.domain.load;

import java.time.Instant;
import java.util.Objects;

/**
 * ENR-04 demand-response / V2G enrollment and shadow export plan.
 * Grid export and live bidirectional dispatch stay unauthorized.
 */
public record V2gProgramEnrollment(
        String id,
        String organizationId,
        String siteId,
        String stationId,
        int evseId,
        String vehicleId,
        String utilityProgramId,
        boolean vehicleCompatible,
        boolean evseCompatible,
        boolean protocolSupportsBidirectional,
        boolean driverOptIn,
        int exportLimitWatts,
        int plannedExportWatts,
        V2gProgramStatus status,
        boolean gridExportAuthorized,
        String rationale,
        int version,
        Instant createdAt,
        Instant updatedAt
) {
    public V2gProgramEnrollment {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(organizationId, "organizationId");
        Objects.requireNonNull(siteId, "siteId");
        Objects.requireNonNull(stationId, "stationId");
        Objects.requireNonNull(utilityProgramId, "utilityProgramId");
        Objects.requireNonNull(status, "status");
        Objects.requireNonNull(rationale, "rationale");
        Objects.requireNonNull(createdAt, "createdAt");
        Objects.requireNonNull(updatedAt, "updatedAt");
        if (evseId <= 0) {
            throw new IllegalArgumentException("evseId must be > 0");
        }
        if (exportLimitWatts < 0 || plannedExportWatts < 0) {
            throw new IllegalArgumentException("export watts must be >= 0");
        }
        if (plannedExportWatts > exportLimitWatts) {
            throw new IllegalArgumentException("plannedExportWatts must not exceed exportLimitWatts");
        }
        if (gridExportAuthorized) {
            throw new IllegalArgumentException("grid export must stay unauthorized in this foundation");
        }
        if (version < 1) {
            throw new IllegalArgumentException("version must be >= 1");
        }
        if (rationale.isBlank()) {
            throw new IllegalArgumentException("rationale must not be blank");
        }
    }
}
