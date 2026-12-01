package com.voltgrid.station.api.graphql;

import jakarta.validation.constraints.NotBlank;

public record AssignAuthorizationTokenInput(
        @NotBlank String organizationId,
        @NotBlank String tokenId,
        String assignedUserId,
        String assignedVehicleId
) {
}
