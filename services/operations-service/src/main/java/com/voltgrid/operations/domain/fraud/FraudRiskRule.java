package com.voltgrid.operations.domain.fraud;

import java.time.Instant;
import java.util.Objects;

public record FraudRiskRule(
        String id,
        String organizationId,
        String ruleKey,
        int version,
        FraudSignalType signalType,
        String explanationTemplate,
        boolean active,
        Instant createdAt
) {
    public FraudRiskRule {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(organizationId, "organizationId");
        Objects.requireNonNull(ruleKey, "ruleKey");
        Objects.requireNonNull(signalType, "signalType");
        Objects.requireNonNull(explanationTemplate, "explanationTemplate");
        Objects.requireNonNull(createdAt, "createdAt");
        if (version < 1) {
            throw new IllegalArgumentException("version must be >= 1");
        }
    }
}
