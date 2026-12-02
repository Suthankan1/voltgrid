package com.voltgrid.station.api.graphql;

import com.voltgrid.station.domain.lankaqr.LankaQrIntentStatus;
import com.voltgrid.station.domain.lankaqr.LankaQrPaymentIntent;

public record LankaQrPaymentIntentView(
        String id,
        String organizationId,
        String orderReference,
        String sessionOrOrderId,
        String amountLkr,
        String expiresAt,
        LankaQrIntentStatus status,
        boolean liveCaptureAuthorized,
        String disclosureNote,
        int version,
        String createdAt,
        String updatedAt
) {
    public static LankaQrPaymentIntentView from(LankaQrPaymentIntent intent) {
        return new LankaQrPaymentIntentView(
                intent.id(),
                intent.organizationId(),
                intent.orderReference(),
                intent.sessionOrOrderId(),
                intent.amountLkr().toPlainString(),
                intent.expiresAt().toString(),
                intent.status(),
                intent.liveCaptureAuthorized(),
                intent.disclosureNote(),
                intent.version(),
                intent.createdAt().toString(),
                intent.updatedAt().toString()
        );
    }
}
