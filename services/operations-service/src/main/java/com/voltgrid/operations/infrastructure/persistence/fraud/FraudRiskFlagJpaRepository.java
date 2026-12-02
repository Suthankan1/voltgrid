package com.voltgrid.operations.infrastructure.persistence.fraud;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface FraudRiskFlagJpaRepository extends JpaRepository<FraudRiskFlagEntity, String> {

    Optional<FraudRiskFlagEntity> findByOrganizationIdAndOperationRef(String organizationId, String operationRef);

    @Query(value = """
            SELECT * FROM fraud_risk_flags
            WHERE organization_id = :org AND review_status = 'QUEUED'
            ORDER BY created_at ASC, id ASC LIMIT :maxRows
            """, nativeQuery = true)
    List<FraudRiskFlagEntity> findFirstQueued(@Param("org") String organizationId, @Param("maxRows") int maxRows);

    @Query(value = """
            SELECT * FROM fraud_risk_flags
            WHERE organization_id = :org AND review_status = 'QUEUED' AND (created_at, id) > (:createdAt, :id)
            ORDER BY created_at ASC, id ASC LIMIT :maxRows
            """, nativeQuery = true)
    List<FraudRiskFlagEntity> findQueuedAfter(@Param("org") String organizationId, @Param("createdAt") Instant createdAt,
                                               @Param("id") String id, @Param("maxRows") int maxRows);

    List<FraudRiskFlagEntity> findByOrganizationIdAndSubjectTypeAndSubjectIdOrderByCreatedAtDesc(
            String organizationId,
            String subjectType,
            String subjectId
    );
}
