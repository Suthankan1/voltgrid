package com.voltgrid.operations.infrastructure.persistence.sla;

import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface SlaMetricSnapshotJpaRepository extends JpaRepository<SlaMetricSnapshotEntity, String> {

    Optional<SlaMetricSnapshotEntity> findByWindowIdAndMetricType(String windowId, String metricType);

    List<SlaMetricSnapshotEntity> findByOrganizationIdOrderByComputedAtAscIdAsc(String organizationId, Limit limit);

    @Query(value = """
            SELECT * FROM sla_metric_snapshots
            WHERE organization_id = :org AND (computed_at, id) > (:computedAt, :id)
            ORDER BY computed_at ASC, id ASC LIMIT :maxRows
            """, nativeQuery = true)
    List<SlaMetricSnapshotEntity> findPageAfter(@Param("org") String organizationId,
                                                @Param("computedAt") Instant computedAt,
                                                @Param("id") String id,
                                                @Param("maxRows") int maxRows);
}
