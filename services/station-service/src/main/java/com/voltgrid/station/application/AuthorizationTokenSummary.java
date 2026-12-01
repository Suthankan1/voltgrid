package com.voltgrid.station.application;

/**
 * AUTH-01 operator-facing token summary. Never carries raw RFID — suffix only.
 */
public record AuthorizationTokenSummary(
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
}
