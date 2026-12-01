package com.voltgrid.station.api.graphql;

public record RejectCommissioningCaseInput(
        String organizationId,
        String caseId,
        String reason
) {
}
