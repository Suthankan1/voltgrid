package com.voltgrid.station.domain.fleet;

import java.time.Instant;
import java.util.Objects;

public record FleetVehicleAssignment(
        String id,
        String organizationId,
        String fleetId,
        String vehicleId,
        String driverSubjectId,
        String depotId,
        Instant effectiveFrom,
        Instant effectiveTo,
        Instant createdAt
) {
    public FleetVehicleAssignment {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(organizationId, "organizationId");
        Objects.requireNonNull(fleetId, "fleetId");
        Objects.requireNonNull(vehicleId, "vehicleId");
        Objects.requireNonNull(effectiveFrom, "effectiveFrom");
        Objects.requireNonNull(createdAt, "createdAt");
        // Allow equal endpoints for same-instant close on a fixed clock; active window is [from, to).
        if (effectiveTo != null && effectiveTo.isBefore(effectiveFrom)) {
            throw new IllegalArgumentException("effectiveTo must not be before effectiveFrom");
        }
    }

    public boolean isActiveAt(Instant instant) {
        if (instant.isBefore(effectiveFrom)) {
            return false;
        }
        return effectiveTo == null || instant.isBefore(effectiveTo);
    }
}
