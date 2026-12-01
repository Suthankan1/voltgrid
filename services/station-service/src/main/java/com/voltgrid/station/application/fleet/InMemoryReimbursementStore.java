package com.voltgrid.station.application.fleet;

import com.voltgrid.station.domain.fleet.FleetReimbursementClaim;
import com.voltgrid.station.domain.fleet.FleetReimbursementPolicy;
import com.voltgrid.station.domain.fleet.ReimbursementChargingType;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Unit-test / local-fixture store only. Production uses {@code JpaReimbursementStore}.
 */
public class InMemoryReimbursementStore implements ReimbursementStore {

    private final Map<String, FleetReimbursementPolicy> policies = new ConcurrentHashMap<>();
    private final Map<String, FleetReimbursementClaim> claims = new ConcurrentHashMap<>();

    @Override
    public FleetReimbursementPolicy savePolicy(FleetReimbursementPolicy policy) {
        policies.put(policy.id(), policy);
        return policy;
    }

    @Override
    public Optional<FleetReimbursementPolicy> findActivePolicy(
            String fleetId, ReimbursementChargingType chargingType
    ) {
        return policies.values().stream()
                .filter(p -> p.fleetId().equals(fleetId)
                        && p.chargingType() == chargingType
                        && "ACTIVE".equals(p.status()))
                .max(Comparator.comparingInt(FleetReimbursementPolicy::version));
    }

    @Override
    public FleetReimbursementClaim saveClaim(FleetReimbursementClaim claim) {
        claims.put(claim.id(), claim);
        return claim;
    }

    @Override
    public Optional<FleetReimbursementClaim> findClaimById(String claimId) {
        return Optional.ofNullable(claims.get(claimId));
    }

    @Override
    public Optional<FleetReimbursementClaim> findClaimByEvidence(String organizationId, String evidenceRef) {
        return claims.values().stream()
                .filter(c -> c.organizationId().equals(organizationId)
                        && c.evidenceRef().equals(evidenceRef))
                .findFirst();
    }

    @Override
    public List<FleetReimbursementClaim> listClaimsByFleet(String fleetId) {
        List<FleetReimbursementClaim> result = new ArrayList<>();
        for (FleetReimbursementClaim claim : claims.values()) {
            if (claim.fleetId().equals(fleetId)) {
                result.add(claim);
            }
        }
        result.sort(Comparator.comparing(FleetReimbursementClaim::createdAt));
        return result;
    }
}
