package com.voltgrid.station.infrastructure.persistence.jpa;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface FleetAllowanceLedgerJpaRepository extends JpaRepository<FleetAllowanceLedgerEntryEntity, String> {

    Optional<FleetAllowanceLedgerEntryEntity> findByOrganizationIdAndOperationRef(
            String organizationId,
            String operationRef
    );

    List<FleetAllowanceLedgerEntryEntity> findByRuleIdOrderByCreatedAtAsc(String ruleId);
}
