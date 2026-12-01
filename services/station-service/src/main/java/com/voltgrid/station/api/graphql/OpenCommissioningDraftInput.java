package com.voltgrid.station.api.graphql;

public record OpenCommissioningDraftInput(
        String organizationId,
        String siteId,
        String caseKey,
        Double capacityKw,
        String technicianUserId
) {
}
