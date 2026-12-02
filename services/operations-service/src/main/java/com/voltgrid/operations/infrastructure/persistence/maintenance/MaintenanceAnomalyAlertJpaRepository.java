package com.voltgrid.operations.infrastructure.persistence.maintenance;

import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;

public interface MaintenanceAnomalyAlertJpaRepository extends JpaRepository<MaintenanceAnomalyAlertEntity, String> {

    List<MaintenanceAnomalyAlertEntity> findByOrganizationIdOrderByCreatedAtAscIdAsc(String organizationId, Limit limit);

    @Query(value = """
            SELECT * FROM maintenance_anomaly_alerts
            WHERE organization_id = :org AND (created_at, id) > (:createdAt, :id)
            ORDER BY created_at ASC, id ASC LIMIT :maxRows
            """, nativeQuery = true)
    List<MaintenanceAnomalyAlertEntity> findPageAfter(@Param("org") String organizationId,
                                                     @Param("createdAt") Instant createdAt,
                                                     @Param("id") String id,
                                                     @Param("maxRows") int maxRows);
}
