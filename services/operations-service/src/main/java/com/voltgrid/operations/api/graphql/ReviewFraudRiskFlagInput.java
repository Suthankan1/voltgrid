package com.voltgrid.operations.api.graphql;

public record ReviewFraudRiskFlagInput(
        String organizationId,
        String flagId,
        String decision,
        String note
) {
}
