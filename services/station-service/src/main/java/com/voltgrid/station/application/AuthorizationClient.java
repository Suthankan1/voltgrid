package com.voltgrid.station.application;

import java.util.List;
import java.util.Optional;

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

    /**
     * INT-04 Plug & Charge readiness. Defaults reject so authorize-only doubles remain valid.
     */
    default PlugAndChargeStatusView plugAndChargeStatus(String organizationId) {
        throw new UnsupportedOperationException("plugAndChargeStatus not supported by this AuthorizationClient");
    }

    default List<PlugAndChargeCertificateView> listPlugAndChargeCertificates(String organizationId) {
        throw new UnsupportedOperationException("listPlugAndChargeCertificates not supported by this AuthorizationClient");
    }

    default Optional<PlugAndChargeCertificateView> getPlugAndChargeCertificate(
            String organizationId,
            String certificateId
    ) {
        throw new UnsupportedOperationException("getPlugAndChargeCertificate not supported by this AuthorizationClient");
    }

    default PlugAndChargeCertificateView registerSandboxPlugAndChargeCertificate(
            String organizationId,
            String kind,
            String subjectIdentity,
            String certificateMaterialForFingerprint,
            String issuerFingerprintSha256,
            String notBefore,
            String notAfter,
            boolean chainLinksToIssuer,
            boolean markedRevoked,
            String expectedSubjectIdentity
    ) {
        throw new UnsupportedOperationException("registerSandboxPlugAndChargeCertificate not supported by this AuthorizationClient");
    }

    default PlugAndChargeCertificateView rotateSandboxPlugAndChargeCertificate(
            String organizationId,
            String certificateId,
            String newCertificateMaterialForFingerprint,
            String notBefore,
            String notAfter
    ) {
        throw new UnsupportedOperationException("rotateSandboxPlugAndChargeCertificate not supported by this AuthorizationClient");
    }

    default void activatePlugAndChargeProduction(String organizationId, String certificateId) {
        throw new UnsupportedOperationException("activatePlugAndChargeProduction not supported by this AuthorizationClient");
    }
}
