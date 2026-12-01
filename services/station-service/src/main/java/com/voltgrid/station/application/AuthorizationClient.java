package com.voltgrid.station.application;

import java.util.List;

public interface AuthorizationClient {

    AuthorizationResult authorize(
            String stationId,
            String idToken
    );

    /**
     * AUTH-01 product surface: issue a tenant-scoped token fingerprint. Raw idToken is
     * forwarded to Authorization Service and never persisted by Station.
     * Default rejects so authorize-only test doubles remain valid.
     */
    default IssuedAuthorizationTokenView issueToken(
            String organizationId,
            String idToken,
            String actorId,
            String displayLabel,
            String expiresAt
    ) {
        throw new UnsupportedOperationException("issueToken not supported by this AuthorizationClient");
    }

    default AuthorizationTokenSummary assignToken(
            String tokenId,
            String organizationId,
            String actorId,
            String assignedUserId,
            String assignedVehicleId
    ) {
        throw new UnsupportedOperationException("assignToken not supported by this AuthorizationClient");
    }

    default boolean revokeToken(
            String tokenId,
            String organizationId,
            String actorId
    ) {
        throw new UnsupportedOperationException("revokeToken not supported by this AuthorizationClient");
    }

    default List<AuthorizationTokenSummary> listTokens(String organizationId) {
        throw new UnsupportedOperationException("listTokens not supported by this AuthorizationClient");
    }
}
