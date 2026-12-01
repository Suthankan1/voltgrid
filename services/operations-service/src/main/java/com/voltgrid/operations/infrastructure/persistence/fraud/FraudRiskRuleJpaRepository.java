package com.voltgrid.operations.infrastructure.persistence.fraud;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface FraudRiskRuleJpaRepository extends JpaRepository<FraudRiskRuleEntity, String> {

    Optional<FraudRiskRuleEntity> findFirstByOrganizationIdAndRuleKeyAndStatusOrderByVersionDesc(
            String organizationId,
            String ruleKey,
            String status
    );
}
