package com.voltgrid.station.api.graphql;

public record RequestRefundInput(
        String organizationId,
        String receiptId,
        Double amountLkr,
        String reasonCode,
        String idempotencyKey
) {
}
