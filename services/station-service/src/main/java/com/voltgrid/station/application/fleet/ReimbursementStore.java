package com.voltgrid.station.application.fleet;

import com.voltgrid.station.domain.fleet.FleetReimbursementClaim;
import com.voltgrid.station.domain.fleet.FleetReimbursementPolicy;
import com.voltgrid.station.domain.fleet.ReimbursementChargingType;

import java.util.List;
import java.util.Optional;

public interface ReimbursementStore {

    FleetReimbursementPolicy savePolicy(FleetReimbursementPolicy policy);

    Optional<FleetReimbursementPolicy> findActivePolicy(
            String fleetId, ReimbursementChargingType chargingType);

    FleetReimbursementClaim saveClaim(FleetReimbursementClaim claim);

    Optional<FleetReimbursementClaim> findClaimById(String claimId);

    Optional<FleetReimbursementClaim> findClaimByEvidence(String organizationId, String evidenceRef);

    List<FleetReimbursementClaim> listClaimsByFleet(String fleetId);
}
