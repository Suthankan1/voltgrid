package com.voltgrid.station.api.graphql;

public record CreateSandboxLicensedGatewayIntentInput(
        String organizationId,
        String idempotencyKey,
        String sessionOrOrderId,
        String paymentOption,
        String amountLkr,
        Integer ttlSeconds
) {
}
