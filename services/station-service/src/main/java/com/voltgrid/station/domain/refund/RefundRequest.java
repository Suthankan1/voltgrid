package com.voltgrid.station.domain.refund;

import com.voltgrid.station.domain.tariff.TariffVersion;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;

public record RefundRequest(
        String id,
        String organizationId,
        String receiptId,
        String stationId,
        String transactionId,
        BigDecimal amountLkr,
        String currency,
        RefundStatus status,
        String reasonCode,
        ProviderPayoutStatus providerPayoutStatus,
        String ledgerGroupId,
        String idempotencyKey,
        Instant createdAt,
        String createdBy
) {
    public RefundRequest {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(organizationId, "organizationId");
        Objects.requireNonNull(receiptId, "receiptId");
        Objects.requireNonNull(stationId, "stationId");
        Objects.requireNonNull(transactionId, "transactionId");
        Objects.requireNonNull(amountLkr, "amountLkr");
        Objects.requireNonNull(currency, "currency");
        Objects.requireNonNull(status, "status");
        Objects.requireNonNull(reasonCode, "reasonCode");
        Objects.requireNonNull(providerPayoutStatus, "providerPayoutStatus");
        Objects.requireNonNull(idempotencyKey, "idempotencyKey");
        Objects.requireNonNull(createdAt, "createdAt");
        Objects.requireNonNull(createdBy, "createdBy");
        if (!TariffVersion.CURRENCY_LKR.equals(currency)) {
            throw new IllegalArgumentException("Only LKR currency is supported");
        }
        if (amountLkr.signum() <= 0) {
            throw new IllegalArgumentException("amountLkr must be positive");
        }
        if (reasonCode.isBlank()) {
            throw new IllegalArgumentException("reasonCode is required");
        }
    }
}
