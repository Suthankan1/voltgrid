package com.voltgrid.station.infrastructure.persistence.jpa;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ReconciliationDiscrepancyJpaRepository extends JpaRepository<ReconciliationDiscrepancyEntity, String> {

    List<ReconciliationDiscrepancyEntity> findByOrganizationIdAndStatusOrderByCreatedAtDesc(
            String organizationId,
            String status
    );
}
