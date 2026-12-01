package com.voltgrid.operations.infrastructure.persistence.sla;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SlaMetricSnapshotJpaRepository extends JpaRepository<SlaMetricSnapshotEntity, String> {

    Optional<SlaMetricSnapshotEntity> findByWindowIdAndMetricType(String windowId, String metricType);

    List<SlaMetricSnapshotEntity> findByOrganizationIdOrderByComputedAtAsc(String organizationId);
}
