package com.voltgrid.station.api.graphql;

public record ReconcileSandboxRoamingCdrInput(
        String organizationId,
        String partnerPartyId,
        String cdrId,
        String tariffVersionId,
        String expectedAmountLkr,
        String partnerAmountLkr
) {
}
