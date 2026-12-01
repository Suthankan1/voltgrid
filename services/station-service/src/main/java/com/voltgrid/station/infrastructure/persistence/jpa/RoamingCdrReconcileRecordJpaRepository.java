package com.voltgrid.station.infrastructure.persistence.jpa;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface RoamingCdrReconcileRecordJpaRepository
        extends JpaRepository<RoamingCdrReconcileRecordEntity, String> {

    List<RoamingCdrReconcileRecordEntity> findByOrganizationIdOrderByCreatedAtAsc(String organizationId);
}
