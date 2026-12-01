package com.voltgrid.station.api.graphql;

public record CreditSandboxWalletInput(
        String organizationId,
        String accountId,
        String amountLkr,
        String idempotencyKey
) {
}
