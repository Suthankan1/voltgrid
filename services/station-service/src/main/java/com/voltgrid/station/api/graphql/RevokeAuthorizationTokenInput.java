package com.voltgrid.station.api.graphql;

import jakarta.validation.constraints.NotBlank;

public record RevokeAuthorizationTokenInput(
        @NotBlank String organizationId,
        @NotBlank String tokenId
) {
}
