package com.voltgrid.operations.application.fraud;

import com.voltgrid.operations.application.CollectionPosition;
import com.voltgrid.operations.domain.fraud.FraudReviewStatus;
import com.voltgrid.operations.domain.fraud.FraudRiskFlag;
import com.voltgrid.operations.domain.fraud.FraudRiskRule;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Unit-test / local-fixture store only. Production uses {@code JpaFraudRiskStore}.
 */
public class InMemoryFraudRiskStore implements FraudRiskStore {

    private final Map<String, FraudRiskRule> rules = new ConcurrentHashMap<>();
    private final Map<String, FraudRiskFlag> flags = new ConcurrentHashMap<>();

    @Override
    public FraudRiskRule saveRule(FraudRiskRule rule) {
        rules.put(rule.id(), rule);
        return rule;
    }

    @Override
    public Optional<FraudRiskRule> findActiveRule(String organizationId, String ruleKey) {
        return rules.values().stream()
                .filter(r -> r.organizationId().equals(organizationId)
                        && r.ruleKey().equals(ruleKey)
                        && r.active())
                .max(Comparator.comparingInt(FraudRiskRule::version));
    }

    @Override
    public Optional<FraudRiskRule> findRuleById(String ruleId) {
        return Optional.ofNullable(rules.get(ruleId));
    }

    @Override
    public FraudRiskFlag saveFlag(FraudRiskFlag flag) {
        flags.put(flag.id(), flag);
        return flag;
    }

    @Override
    public Optional<FraudRiskFlag> findFlagById(String flagId) {
        return Optional.ofNullable(flags.get(flagId));
    }

    @Override
    public Optional<FraudRiskFlag> findByOperationRef(String organizationId, String operationRef) {
        return flags.values().stream()
                .filter(f -> f.organizationId().equals(organizationId)
                        && f.operationRef().equals(operationRef))
                .findFirst();
    }

    @Override
    public List<FraudRiskFlag> listQueued(String organizationId, CollectionPosition after, int limit) {
        return flags.values().stream()
                .filter(flag -> flag.organizationId().equals(organizationId) && flag.reviewStatus() == FraudReviewStatus.QUEUED)
                .filter(flag -> after == null || after.isFollowedByAscendingTime(flag.createdAt(), flag.id()))
                .sorted(Comparator.comparing(FraudRiskFlag::createdAt).thenComparing(FraudRiskFlag::id))
                .limit(limit)
                .toList();
    }

    @Override
    public List<FraudRiskFlag> listBySubject(String organizationId, String subjectType, String subjectId) {
        List<FraudRiskFlag> result = new ArrayList<>();
        for (FraudRiskFlag flag : flags.values()) {
            if (flag.organizationId().equals(organizationId)
                    && flag.subjectType().equals(subjectType)
                    && flag.subjectId().equals(subjectId)) {
                result.add(flag);
            }
        }
        result.sort(Comparator.comparing(FraudRiskFlag::createdAt).reversed());
        return result;
    }
}
