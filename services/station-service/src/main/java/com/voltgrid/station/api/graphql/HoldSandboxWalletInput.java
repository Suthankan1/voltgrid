package com.voltgrid.station.api.graphql;

public record HoldSandboxWalletInput(
        String organizationId,
        String accountId,
        String amountLkr
) {
}
