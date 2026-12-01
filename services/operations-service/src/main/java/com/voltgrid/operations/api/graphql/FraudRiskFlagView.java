package com.voltgrid.operations.api.graphql;

import com.voltgrid.operations.domain.fraud.FraudRiskFlag;

public record FraudRiskFlagView(
        String id,
        String organizationId,
        String ruleId,
        String signalType,
        String subjectType,
        String subjectId,
        String operationRef,
        String explanation,
        String evidenceRedacted,
        String reviewStatus,
        String reviewerUserId,
        String reviewDecision,
        String reviewNote,
        String createdAt,
        String reviewedAt,
        boolean adverseActionApplied
) {
    public static FraudRiskFlagView from(FraudRiskFlag flag) {
        return new FraudRiskFlagView(
                flag.id(),
                flag.organizationId(),
                flag.ruleId(),
                flag.signalType().name(),
                flag.subjectType(),
                flag.subjectId(),
                flag.operationRef(),
                flag.explanation(),
                flag.evidenceRedacted(),
                flag.reviewStatus().name(),
                flag.reviewerUserId(),
                flag.reviewDecision() == null ? null : flag.reviewDecision().name(),
                flag.reviewNote(),
                flag.createdAt().toString(),
                flag.reviewedAt() == null ? null : flag.reviewedAt().toString(),
                false
        );
    }
}
