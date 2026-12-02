package com.voltgrid.station.api.graphql;

public record ReviewReimbursementClaimInput(
        String organizationId,
        String claimId,
        String note
) {
}
