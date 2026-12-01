package com.voltgrid.station.api.graphql;

public record ApproveCommissioningCaseInput(
        String organizationId,
        String caseId,
        String expiresAt
) {
}
