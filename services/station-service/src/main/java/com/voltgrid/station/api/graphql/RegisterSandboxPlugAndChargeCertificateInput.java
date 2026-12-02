package com.voltgrid.station.api.graphql;

public record RegisterSandboxPlugAndChargeCertificateInput(
        String organizationId,
        String kind,
        String subjectIdentity,
        String certificateMaterialForFingerprint,
        String issuerFingerprintSha256,
        String notBefore,
        String notAfter,
        Boolean chainLinksToIssuer,
        Boolean markedRevoked,
        String expectedSubjectIdentity
) {
}
