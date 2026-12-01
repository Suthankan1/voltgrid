package com.voltgrid.station.domain.fleet;

import java.time.Instant;
import java.util.Objects;

public record FleetReimbursementClaim(
        String id,
        String organizationId,
        String fleetId,
        String policyId,
        String driverSubjectId,
        String vehicleId,
        ReimbursementChargingType chargingType,
        String evidenceRef,
        String sessionRef,
        long energyWh,
        long claimedMinor,
        Long approvedMinor,
        String currency,
        ReimbursementClaimStatus status,
        String reviewNote,
        String policySnapshot,
        Instant createdAt,
        Instant updatedAt
) {
    public FleetReimbursementClaim {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(organizationId, "organizationId");
        Objects.requireNonNull(fleetId, "fleetId");
        Objects.requireNonNull(policyId, "policyId");
        Objects.requireNonNull(driverSubjectId, "driverSubjectId");
        Objects.requireNonNull(chargingType, "chargingType");
        Objects.requireNonNull(evidenceRef, "evidenceRef");
        Objects.requireNonNull(currency, "currency");
        Objects.requireNonNull(status, "status");
        Objects.requireNonNull(policySnapshot, "policySnapshot");
        Objects.requireNonNull(createdAt, "createdAt");
        Objects.requireNonNull(updatedAt, "updatedAt");
        if (energyWh <= 0) {
            throw new IllegalArgumentException("energyWh must be > 0");
        }
        if (claimedMinor < 0) {
            throw new IllegalArgumentException("claimedMinor must be >= 0");
        }
        if (approvedMinor != null && approvedMinor < 0) {
            throw new IllegalArgumentException("approvedMinor must be >= 0");
        }
    }
}
