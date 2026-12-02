package com.voltgrid.station.application;

/**
 * INT-04 sandbox certificate summary returned from Authorization Service.
 * Fingerprints only — never raw PEMs.
 */
public record PlugAndChargeCertificateView(
        String id,
        String organizationId,
        String kind,
        String subjectIdentity,
        String fingerprintSha256,
        String issuerFingerprintSha256,
        String notBefore,
        String notAfter,
        String status,
        boolean chainValid,
        boolean revoked,
        boolean productionActivated,
        String verificationNote,
        int version,
        String createdAt,
        String updatedAt
) {
}
