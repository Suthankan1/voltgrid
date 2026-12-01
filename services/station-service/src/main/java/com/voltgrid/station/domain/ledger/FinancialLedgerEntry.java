package com.voltgrid.station.domain.ledger;

import com.voltgrid.station.domain.tariff.TariffVersion;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;

/** Append-only LKR journal line. History is never rewritten. */
public record FinancialLedgerEntry(
        String id,
        String organizationId,
        String entryGroupId,
        LedgerEntryType entryType,
        BigDecimal amountLkr,
        String currency,
        String accountCode,
        String referenceType,
        String referenceId,
        String stationId,
        String transactionId,
        String receiptId,
        String idempotencyKey,
        Instant createdAt,
        String createdBy
) {
    public FinancialLedgerEntry {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(organizationId, "organizationId");
        Objects.requireNonNull(entryGroupId, "entryGroupId");
        Objects.requireNonNull(entryType, "entryType");
        Objects.requireNonNull(amountLkr, "amountLkr");
        Objects.requireNonNull(currency, "currency");
        Objects.requireNonNull(accountCode, "accountCode");
        Objects.requireNonNull(referenceType, "referenceType");
        Objects.requireNonNull(referenceId, "referenceId");
        Objects.requireNonNull(idempotencyKey, "idempotencyKey");
        Objects.requireNonNull(createdAt, "createdAt");
        Objects.requireNonNull(createdBy, "createdBy");
        if (!TariffVersion.CURRENCY_LKR.equals(currency)) {
            throw new IllegalArgumentException("Only LKR currency is supported");
        }
        if (amountLkr.signum() <= 0) {
            throw new IllegalArgumentException("amountLkr must be positive");
        }
        if (amountLkr.scale() > 2) {
            throw new IllegalArgumentException("amountLkr scale must be <= 2");
        }
    }
}
