package com.voltgrid.station.api.graphql;

import com.voltgrid.station.application.AuthorizationTokenSummary;

public record AuthorizationToken(
        String tokenId,
        String organizationId,
        String tokenSuffix,
        String status,
        String displayLabel,
        String assignedUserId,
        String assignedVehicleId,
        String expiresAt,
        String revokedAt,
        String createdAt
) {
    public static AuthorizationToken from(AuthorizationTokenSummary summary) {
        return new AuthorizationToken(
                summary.tokenId(),
                summary.organizationId(),
                summary.tokenSuffix() == null ? "" : summary.tokenSuffix(),
                summary.status() == null ? "" : summary.status(),
                blankToNull(summary.displayLabel()),
                blankToNull(summary.assignedUserId()),
                blankToNull(summary.assignedVehicleId()),
                blankToNull(summary.expiresAt()),
                blankToNull(summary.revokedAt()),
                blankToNull(summary.createdAt())
        );
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value;
    }
}
