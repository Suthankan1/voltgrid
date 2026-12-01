package com.voltgrid.station.infrastructure.persistence.jpa;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface FleetReimbursementClaimJpaRepository extends JpaRepository<FleetReimbursementClaimEntity, String> {

    Optional<FleetReimbursementClaimEntity> findByOrganizationIdAndEvidenceRef(
            String organizationId,
            String evidenceRef
    );

    List<FleetReimbursementClaimEntity> findByFleetIdOrderByCreatedAtAsc(String fleetId);
}
