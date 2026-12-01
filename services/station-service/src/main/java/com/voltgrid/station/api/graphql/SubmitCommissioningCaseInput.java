package com.voltgrid.station.api.graphql;

public record SubmitCommissioningCaseInput(
        String organizationId,
        String caseId
) {
}
