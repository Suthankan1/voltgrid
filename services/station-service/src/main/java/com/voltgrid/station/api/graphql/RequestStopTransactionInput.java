package com.voltgrid.station.api.graphql;

import jakarta.validation.constraints.NotBlank;

public record RequestStopTransactionInput(
        @NotBlank String stationId,
        String organizationId,
        @NotBlank String transactionId,
        String idempotencyKey
) {
}
