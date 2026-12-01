package com.voltgrid.station.api.graphql;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record DriverRequestStartInput(
        @NotBlank String stationId,
        String organizationId,
        @NotNull Integer evseId,
        @NotBlank String idempotencyKey
) {
}
