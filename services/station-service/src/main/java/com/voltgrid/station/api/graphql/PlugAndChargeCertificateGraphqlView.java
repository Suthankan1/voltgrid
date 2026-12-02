package com.voltgrid.station.api.graphql;

import com.voltgrid.station.application.PlugAndChargeCertificateView;

public record PlugAndChargeCertificateGraphqlView(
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
    public static PlugAndChargeCertificateGraphqlView from(PlugAndChargeCertificateView view) {
        return new PlugAndChargeCertificateGraphqlView(
                view.id(),
                view.organizationId(),
                view.kind(),
                view.subjectIdentity(),
                view.fingerprintSha256(),
                view.issuerFingerprintSha256(),
                view.notBefore(),
                view.notAfter(),
                view.status(),
                view.chainValid(),
                view.revoked(),
                view.productionActivated(),
                view.verificationNote(),
                view.version(),
                view.createdAt(),
                view.updatedAt()
        );
    }
}
