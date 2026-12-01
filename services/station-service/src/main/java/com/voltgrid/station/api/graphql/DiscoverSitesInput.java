package com.voltgrid.station.api.graphql;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record DiscoverSitesInput(
        @NotBlank String organizationId,
        @NotNull Double southLat,
        @NotNull Double westLng,
        @NotNull Double northLat,
        @NotNull Double eastLng,
        String powerType,
        String connectorStandard,
        String accessibilityStatus,
        Boolean requireDefinitiveAvailability,
        Double minRatedPowerKw,
        Integer page,
        Integer size
) {
}
