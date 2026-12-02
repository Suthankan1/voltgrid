package com.voltgrid.station.api.graphql;

public record CreateSandboxLankaQrIntentInput(
        String organizationId,
        String orderReference,
        String sessionOrOrderId,
        String amountLkr,
        Integer ttlSeconds
) {
}
