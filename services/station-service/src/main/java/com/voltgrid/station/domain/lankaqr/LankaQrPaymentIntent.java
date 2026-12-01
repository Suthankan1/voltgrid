package com.voltgrid.station.domain.lankaqr;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;

/** Sandbox LANKAQR/ad-hoc QR payment intent. No live acquirer capture. */
public record LankaQrPaymentIntent(
        String id,
        String organizationId,
        String orderReference,
        String sessionOrOrderId,
        BigDecimal amountLkr,
        Instant expiresAt,
        LankaQrIntentStatus status,
        boolean liveCaptureAuthorized,
        String disclosureNote,
        int version,
        Instant createdAt,
        Instant updatedAt
) {
    public LankaQrPaymentIntent {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(organizationId, "organizationId");
        Objects.requireNonNull(orderReference, "orderReference");
        Objects.requireNonNull(sessionOrOrderId, "sessionOrOrderId");
        Objects.requireNonNull(amountLkr, "amountLkr");
        Objects.requireNonNull(expiresAt, "expiresAt");
        Objects.requireNonNull(status, "status");
        Objects.requireNonNull(disclosureNote, "disclosureNote");
        Objects.requireNonNull(createdAt, "createdAt");
        Objects.requireNonNull(updatedAt, "updatedAt");
        if (amountLkr.signum() <= 0 || amountLkr.scale() > 2) {
            throw new IllegalArgumentException("amountLkr must be positive with scale <= 2");
        }
        if (liveCaptureAuthorized) {
            throw new IllegalArgumentException("live LANKAQR capture must stay unauthorized");
        }
        if (disclosureNote.isBlank() || orderReference.isBlank()) {
            throw new IllegalArgumentException("orderReference and disclosureNote must not be blank");
        }
        if (version < 1) {
            throw new IllegalArgumentException("version must be >= 1");
        }
    }
}
