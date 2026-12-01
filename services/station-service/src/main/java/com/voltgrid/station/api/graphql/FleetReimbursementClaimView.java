package com.voltgrid.station.api.graphql;

import com.voltgrid.station.domain.fleet.FleetReimbursementClaim;
import com.voltgrid.station.domain.fleet.ReimbursementChargingType;
import com.voltgrid.station.domain.fleet.ReimbursementClaimStatus;

public record FleetReimbursementClaimView(
        String id,
        String organizationId,
        String fleetId,
        String policyId,
        String driverSubjectId,
        String vehicleId,
        ReimbursementChargingType chargingType,
        String evidenceRef,
        String sessionRef,
        int energyWh,
        int claimedMinor,
        Integer approvedMinor,
        String currency,
        ReimbursementClaimStatus status,
        String reviewNote,
        String policySnapshot,
        boolean payoutApplied,
        String createdAt,
        String updatedAt
) {
    public static FleetReimbursementClaimView from(FleetReimbursementClaim claim) {
        return new FleetReimbursementClaimView(
                claim.id(),
                claim.organizationId(),
                claim.fleetId(),
                claim.policyId(),
                claim.driverSubjectId(),
                claim.vehicleId(),
                claim.chargingType(),
                claim.evidenceRef(),
                claim.sessionRef(),
                Math.toIntExact(claim.energyWh()),
                Math.toIntExact(claim.claimedMinor()),
                claim.approvedMinor() == null ? null : Math.toIntExact(claim.approvedMinor()),
                claim.currency(),
                claim.status(),
                claim.reviewNote(),
                claim.policySnapshot(),
                false,
                claim.createdAt().toString(),
                claim.updatedAt().toString()
        );
    }
}
