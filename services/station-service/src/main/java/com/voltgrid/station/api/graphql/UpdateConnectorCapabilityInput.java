package com.voltgrid.station.api.graphql;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/**
 * CORE-03 connector capability update. Null ratings mean unknown; never invent hardware values.
 */
public record UpdateConnectorCapabilityInput(
        @NotBlank String organizationId,
        @NotBlank String stationId,
        @NotNull Integer evseId,
        @NotNull Integer connectorId,
        String connectorStandard,
        String powerType,
        Double ratedCurrentAmps,
        Double ratedPowerKw,
        String supportedCommandsJson,
        String capabilitySource,
        @NotNull Integer expectedCapabilityVersion
) {
}
