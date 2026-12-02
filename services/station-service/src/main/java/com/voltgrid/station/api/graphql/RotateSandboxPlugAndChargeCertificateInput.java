package com.voltgrid.station.api.graphql;

public record RotateSandboxPlugAndChargeCertificateInput(
        String organizationId,
        String certificateId,
        String newCertificateMaterialForFingerprint,
        String notBefore,
        String notAfter
) {
}
