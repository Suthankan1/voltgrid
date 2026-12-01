package com.voltgrid.operations.api.graphql;

import com.voltgrid.operations.domain.fraud.FraudRiskRule;

public record FraudRiskRuleView(
        String id,
        String organizationId,
        String ruleKey,
        int version,
        String signalType,
        String explanationTemplate,
        boolean active,
        String createdAt
) {
    public static FraudRiskRuleView from(FraudRiskRule rule) {
        return new FraudRiskRuleView(
                rule.id(),
                rule.organizationId(),
                rule.ruleKey(),
                rule.version(),
                rule.signalType().name(),
                rule.explanationTemplate(),
                rule.active(),
                rule.createdAt().toString()
        );
    }
}
