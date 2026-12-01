package com.voltgrid.station.api.graphql;

import jakarta.validation.constraints.NotBlank;

public record CreateTariffQuoteInput(
        @NotBlank String organizationId,
        String siteId,
        String stationId,
        Integer evseId,
        Double energyKwh,
        Double durationMinutes,
        Double idleMinutes
) {
}
