package com.voltgrid.station.api.graphql;

public record ApproveReimbursementClaimInput(
        String organizationId,
        String claimId,
        Integer approvedMinor,
        String note
) {
}
