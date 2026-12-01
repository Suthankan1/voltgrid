package com.voltgrid.station.api.graphql;

import jakarta.validation.constraints.NotBlank;

public record DriverRequestStopInput(
        @NotBlank String stationId,
        String organizationId,
        @NotBlank String ownedSessionTransactionId,
        @NotBlank String idempotencyKey
) {
}
