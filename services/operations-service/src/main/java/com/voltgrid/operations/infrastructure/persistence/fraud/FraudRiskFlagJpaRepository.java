package com.voltgrid.operations.infrastructure.persistence.fraud;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface FraudRiskFlagJpaRepository extends JpaRepository<FraudRiskFlagEntity, String> {

    Optional<FraudRiskFlagEntity> findByOrganizationIdAndOperationRef(String organizationId, String operationRef);

    List<FraudRiskFlagEntity> findByOrganizationIdAndReviewStatusOrderByCreatedAtAscIdAsc(
            String organizationId,
            String reviewStatus,
            Pageable pageable
    );

    List<FraudRiskFlagEntity> findByOrganizationIdAndSubjectTypeAndSubjectIdOrderByCreatedAtDesc(
            String organizationId,
            String subjectType,
            String subjectId
    );
}
