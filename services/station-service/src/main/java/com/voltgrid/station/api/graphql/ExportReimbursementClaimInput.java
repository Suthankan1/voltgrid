package com.voltgrid.station.api.graphql;

public record ExportReimbursementClaimInput(
        String organizationId,
        String claimId
) {
}
