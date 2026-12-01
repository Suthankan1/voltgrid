package com.voltgrid.operations.api.graphql;

import java.util.List;

public record EvaluateFraudRiskInput(
        String organizationId,
        String signalType,
        String subjectType,
        String subjectId,
        String operationRef,
        Boolean idempotentRetry,
        List<String> evidenceEntries
) {
}
