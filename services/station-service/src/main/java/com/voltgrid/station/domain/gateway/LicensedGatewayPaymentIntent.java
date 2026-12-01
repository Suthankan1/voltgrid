package com.voltgrid.station.domain.gateway;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;

/** Sandbox licensed-gateway payment intent. No PAN/CVV; no live capture. */
public record LicensedGatewayPaymentIntent(
        String id,
        String organizationId,
        String idempotencyKey,
        String sessionOrOrderId,
        GatewayPaymentOption paymentOption,
        BigDecimal amountLkr,
        String currencyCode,
        Instant expiresAt,
        GatewayIntentStatus status,
        String providerReference,
        String callbackNonce,
        boolean liveCaptureAuthorized,
        String disclosureNote,
        int version,
        Instant createdAt,
        Instant updatedAt
) {
    public LicensedGatewayPaymentIntent {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(organizationId, "organizationId");
        Objects.requireNonNull(idempotencyKey, "idempotencyKey");
        Objects.requireNonNull(sessionOrOrderId, "sessionOrOrderId");
        Objects.requireNonNull(paymentOption, "paymentOption");
        Objects.requireNonNull(amountLkr, "amountLkr");
        Objects.requireNonNull(currencyCode, "currencyCode");
        Objects.requireNonNull(expiresAt, "expiresAt");
        Objects.requireNonNull(status, "status");
        Objects.requireNonNull(disclosureNote, "disclosureNote");
        Objects.requireNonNull(createdAt, "createdAt");
        Objects.requireNonNull(updatedAt, "updatedAt");
        if (amountLkr.signum() <= 0 || amountLkr.scale() > 2) {
            throw new IllegalArgumentException("amountLkr must be positive with scale <= 2");
        }
        if (!"LKR".equals(currencyCode)) {
            throw new IllegalArgumentException("currencyCode must be LKR");
        }
        if (liveCaptureAuthorized) {
            throw new IllegalArgumentException("live gateway capture must stay unauthorized");
        }
        if (disclosureNote.isBlank() || idempotencyKey.isBlank() || sessionOrOrderId.isBlank()) {
            throw new IllegalArgumentException("idempotencyKey, sessionOrOrderId and disclosureNote must not be blank");
        }
        if (version < 1) {
            throw new IllegalArgumentException("version must be >= 1");
        }
    }
}
