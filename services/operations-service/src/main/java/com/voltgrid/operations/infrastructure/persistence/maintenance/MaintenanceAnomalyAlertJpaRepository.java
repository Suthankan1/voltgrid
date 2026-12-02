package com.voltgrid.operations.infrastructure.persistence.maintenance;

import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface MaintenanceAnomalyAlertJpaRepository extends JpaRepository<MaintenanceAnomalyAlertEntity, String> {

    List<MaintenanceAnomalyAlertEntity> findByOrganizationIdOrderByCreatedAtAscIdAsc(String organizationId, Limit limit);
}
