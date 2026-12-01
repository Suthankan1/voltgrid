package com.voltgrid.operations.domain.fraud;

import java.time.Instant;
import java.util.Objects;

public record FraudRiskFlag(
        String id,
        String organizationId,
        String ruleId,
        FraudSignalType signalType,
        String subjectType,
        String subjectId,
        String operationRef,
        String explanation,
        String evidenceRedacted,
        FraudReviewStatus reviewStatus,
        String reviewerUserId,
        FraudReviewDecision reviewDecision,
        String reviewNote,
        Instant createdAt,
        Instant reviewedAt
) {
    public FraudRiskFlag {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(organizationId, "organizationId");
        Objects.requireNonNull(ruleId, "ruleId");
        Objects.requireNonNull(signalType, "signalType");
        Objects.requireNonNull(subjectType, "subjectType");
        Objects.requireNonNull(subjectId, "subjectId");
        Objects.requireNonNull(operationRef, "operationRef");
        Objects.requireNonNull(explanation, "explanation");
        Objects.requireNonNull(evidenceRedacted, "evidenceRedacted");
        Objects.requireNonNull(reviewStatus, "reviewStatus");
        Objects.requireNonNull(createdAt, "createdAt");
    }
}
