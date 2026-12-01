package com.voltgrid.station.domain.reconciliation;

import com.voltgrid.station.domain.tariff.TariffVersion;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;

public record ReconciliationDiscrepancy(
        String id,
        String organizationId,
        DiscrepancyType discrepancyType,
        DiscrepancyStatus status,
        String currency,
        BigDecimal expectedAmountLkr,
        BigDecimal observedAmountLkr,
        String stationId,
        String transactionId,
        String receiptId,
        String providerEventId,
        String details,
        Instant createdAt,
        Instant resolvedAt
) {
    public ReconciliationDiscrepancy {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(organizationId, "organizationId");
        Objects.requireNonNull(discrepancyType, "discrepancyType");
        Objects.requireNonNull(status, "status");
        Objects.requireNonNull(currency, "currency");
        Objects.requireNonNull(details, "details");
        Objects.requireNonNull(createdAt, "createdAt");
        if (!TariffVersion.CURRENCY_LKR.equals(currency)) {
            throw new IllegalArgumentException("Only LKR currency is supported");
        }
        if (details.isBlank()) {
            throw new IllegalArgumentException("details are required");
        }
    }
}
