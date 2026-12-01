package com.voltgrid.operations.application.fraud;

import com.voltgrid.operations.domain.fraud.FraudSignalType;

import java.util.Map;

public record FraudEvaluationRequest(
        String organizationId,
        FraudSignalType signalType,
        String subjectType,
        String subjectId,
        String operationRef,
        boolean idempotentRetry,
        Map<String, String> evidence
) {
}
