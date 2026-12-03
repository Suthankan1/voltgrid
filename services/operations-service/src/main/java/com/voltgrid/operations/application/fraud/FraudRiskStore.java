package com.voltgrid.operations.application.fraud;

import com.voltgrid.operations.application.CollectionPosition;
import com.voltgrid.operations.domain.fraud.FraudRiskFlag;
import com.voltgrid.operations.domain.fraud.FraudRiskRule;
import com.voltgrid.operations.domain.fraud.FraudSignalType;

import java.util.List;
import java.util.Optional;

public interface FraudRiskStore {

    FraudRiskRule saveRule(FraudRiskRule rule);

    Optional<FraudRiskRule> findActiveRule(String organizationId, String ruleKey);

    Optional<FraudRiskRule> findRuleById(String ruleId);

    FraudRiskFlag saveFlag(FraudRiskFlag flag);

    Optional<FraudRiskFlag> findFlagById(String flagId);

    Optional<FraudRiskFlag> findByOperationRef(String organizationId, String operationRef);

    default List<FraudRiskFlag> listQueued(String organizationId, int limit) {
        return listQueued(organizationId, null, limit);
    }

    List<FraudRiskFlag> listQueued(String organizationId, CollectionPosition after, int limit);

    List<FraudRiskFlag> listBySubject(String organizationId, String subjectType, String subjectId);
}
