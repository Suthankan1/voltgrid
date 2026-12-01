package com.voltgrid.station.infrastructure.persistence.jpa;

import com.voltgrid.station.application.fleet.DuplicateReimbursementException;
import com.voltgrid.station.application.fleet.ReimbursementStore;
import com.voltgrid.station.domain.fleet.FleetReimbursementClaim;
import com.voltgrid.station.domain.fleet.FleetReimbursementPolicy;
import com.voltgrid.station.domain.fleet.ReimbursementChargingType;
import com.voltgrid.station.domain.fleet.ReimbursementClaimStatus;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

/**
 * Durable FLT-03 reimbursement store on Flyway V41.
 * Automatic payout remains {@code ReimbursementPayoutMode.DISABLED}.
 */
@Component
public class JpaReimbursementStore implements ReimbursementStore {

    private final FleetReimbursementPolicyJpaRepository policyRepository;
    private final FleetReimbursementClaimJpaRepository claimRepository;

    public JpaReimbursementStore(
            FleetReimbursementPolicyJpaRepository policyRepository,
            FleetReimbursementClaimJpaRepository claimRepository
    ) {
        this.policyRepository = policyRepository;
        this.claimRepository = claimRepository;
    }

    @Override
    @Transactional
    public FleetReimbursementPolicy savePolicy(FleetReimbursementPolicy policy) {
        Optional<FleetReimbursementPolicyEntity> existing = policyRepository.findById(policy.id());
        if (existing.isPresent()) {
            FleetReimbursementPolicyEntity entity = existing.get();
            entity.replaceMutableState(policy.status(), policy.effectiveTo());
            return toPolicy(policyRepository.saveAndFlush(entity));
        }
        return toPolicy(policyRepository.saveAndFlush(fromPolicy(policy)));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<FleetReimbursementPolicy> findActivePolicy(
            String fleetId,
            ReimbursementChargingType chargingType
    ) {
        return policyRepository.findByFleetIdAndChargingTypeAndStatusOrderByVersionDesc(
                        fleetId,
                        chargingType.name(),
                        "ACTIVE"
                )
                .stream()
                .findFirst()
                .map(JpaReimbursementStore::toPolicy);
    }

    @Override
    @Transactional
    public FleetReimbursementClaim saveClaim(FleetReimbursementClaim claim) {
        Optional<FleetReimbursementClaimEntity> existing = claimRepository.findById(claim.id());
        try {
            if (existing.isPresent()) {
                FleetReimbursementClaimEntity entity = existing.get();
                entity.replaceMutableState(
                        claim.approvedMinor(),
                        claim.status().name(),
                        claim.reviewNote(),
                        claim.updatedAt()
                );
                return toClaim(claimRepository.saveAndFlush(entity));
            }
            return toClaim(claimRepository.saveAndFlush(fromClaim(claim)));
        } catch (DataIntegrityViolationException conflict) {
            throw new DuplicateReimbursementException(
                    "Duplicate reimbursement evidence_ref " + claim.evidenceRef(),
                    conflict
            );
        }
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<FleetReimbursementClaim> findClaimById(String claimId) {
        return claimRepository.findById(claimId).map(JpaReimbursementStore::toClaim);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<FleetReimbursementClaim> findClaimByEvidence(String organizationId, String evidenceRef) {
        return claimRepository.findByOrganizationIdAndEvidenceRef(organizationId, evidenceRef)
                .map(JpaReimbursementStore::toClaim);
    }

    @Override
    @Transactional(readOnly = true)
    public List<FleetReimbursementClaim> listClaimsByFleet(String fleetId) {
        return claimRepository.findByFleetIdOrderByCreatedAtAsc(fleetId).stream()
                .map(JpaReimbursementStore::toClaim)
                .toList();
    }

    private static FleetReimbursementPolicy toPolicy(FleetReimbursementPolicyEntity entity) {
        return new FleetReimbursementPolicy(
                entity.getId(),
                entity.getOrganizationId(),
                entity.getFleetId(),
                entity.getVersion(),
                ReimbursementChargingType.valueOf(entity.getChargingType()),
                entity.getCurrency(),
                entity.getRateMinorPerKwh(),
                entity.getStatus(),
                entity.getEffectiveFrom(),
                entity.getEffectiveTo(),
                entity.getCreatedAt()
        );
    }

    private static FleetReimbursementPolicyEntity fromPolicy(FleetReimbursementPolicy policy) {
        return new FleetReimbursementPolicyEntity(
                policy.id(),
                policy.organizationId(),
                policy.fleetId(),
                policy.version(),
                policy.chargingType().name(),
                policy.currency(),
                policy.rateMinorPerKwh(),
                policy.status(),
                policy.effectiveFrom(),
                policy.effectiveTo(),
                policy.createdAt()
        );
    }

    private static FleetReimbursementClaim toClaim(FleetReimbursementClaimEntity entity) {
        return new FleetReimbursementClaim(
                entity.getId(),
                entity.getOrganizationId(),
                entity.getFleetId(),
                entity.getPolicyId(),
                entity.getDriverSubjectId(),
                entity.getVehicleId(),
                ReimbursementChargingType.valueOf(entity.getChargingType()),
                entity.getEvidenceRef(),
                entity.getSessionRef(),
                entity.getEnergyWh(),
                entity.getClaimedMinor(),
                entity.getApprovedMinor(),
                entity.getCurrency(),
                ReimbursementClaimStatus.valueOf(entity.getStatus()),
                entity.getReviewNote(),
                entity.getPolicySnapshot(),
                entity.getCreatedAt(),
                entity.getUpdatedAt()
        );
    }

    private static FleetReimbursementClaimEntity fromClaim(FleetReimbursementClaim claim) {
        return new FleetReimbursementClaimEntity(
                claim.id(),
                claim.organizationId(),
                claim.fleetId(),
                claim.policyId(),
                claim.driverSubjectId(),
                claim.vehicleId(),
                claim.chargingType().name(),
                claim.evidenceRef(),
                claim.sessionRef(),
                claim.energyWh(),
                claim.claimedMinor(),
                claim.approvedMinor(),
                claim.currency(),
                claim.status().name(),
                claim.reviewNote(),
                claim.policySnapshot(),
                claim.createdAt(),
                claim.updatedAt()
        );
    }
}
