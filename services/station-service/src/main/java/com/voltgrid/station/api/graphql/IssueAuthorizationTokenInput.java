package com.voltgrid.station.api.graphql;

import jakarta.validation.constraints.NotBlank;

public record IssueAuthorizationTokenInput(
        @NotBlank String organizationId,
        @NotBlank String idToken,
        String displayLabel,
        String expiresAt
) {
}
