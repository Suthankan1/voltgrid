package com.voltgrid.operations.api.graphql;

public record UpsertFraudRiskRuleInput(
        String organizationId,
        String ruleKey,
        String signalType,
        String explanationTemplate
) {
}
