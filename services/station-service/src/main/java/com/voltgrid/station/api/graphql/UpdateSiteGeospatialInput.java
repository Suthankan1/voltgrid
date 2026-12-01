package com.voltgrid.station.api.graphql;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record UpdateSiteGeospatialInput(
        @NotBlank String siteId,
        @NotBlank String organizationId,
        Double latitude,
        Double longitude,
        String coordinateSource,
        String timezone,
        String entranceInstructions,
        String amenitiesJson,
        String accessibilityStatus,
        @NotNull Integer expectedMetadataVersion
) {
}
