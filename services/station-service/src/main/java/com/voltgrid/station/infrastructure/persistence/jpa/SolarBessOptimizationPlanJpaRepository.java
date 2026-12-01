package com.voltgrid.station.infrastructure.persistence.jpa;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;

public interface SolarBessOptimizationPlanJpaRepository extends JpaRepository<SolarBessOptimizationPlanEntity, String> {

    List<SolarBessOptimizationPlanEntity> findBySiteIdAndStatusInOrderByCreatedAtAsc(
            String siteId,
            Collection<String> statuses
    );
}
