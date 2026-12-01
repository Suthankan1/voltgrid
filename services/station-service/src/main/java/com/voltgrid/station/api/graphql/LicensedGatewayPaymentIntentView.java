package com.voltgrid.station.api.graphql;

import com.voltgrid.station.domain.gateway.GatewayIntentStatus;
import com.voltgrid.station.domain.gateway.GatewayPaymentOption;
import com.voltgrid.station.domain.gateway.LicensedGatewayPaymentIntent;

public record LicensedGatewayPaymentIntentView(
        String id,
        String organizationId,
        String idempotencyKey,
        String sessionOrOrderId,
        GatewayPaymentOption paymentOption,
        String amountLkr,
        String currencyCode,
        String expiresAt,
        GatewayIntentStatus status,
        String providerReference,
        boolean liveCaptureAuthorized,
        String disclosureNote,
        int version,
        String createdAt,
        String updatedAt
) {
    public static LicensedGatewayPaymentIntentView from(LicensedGatewayPaymentIntent intent) {
        return new LicensedGatewayPaymentIntentView(
                intent.id(),
                intent.organizationId(),
                intent.idempotencyKey(),
                intent.sessionOrOrderId(),
                intent.paymentOption(),
                intent.amountLkr().toPlainString(),
                intent.currencyCode(),
                intent.expiresAt().toString(),
                intent.status(),
                intent.providerReference(),
                intent.liveCaptureAuthorized(),
                intent.disclosureNote(),
                intent.version(),
                intent.createdAt().toString(),
                intent.updatedAt().toString()
        );
    }
}
