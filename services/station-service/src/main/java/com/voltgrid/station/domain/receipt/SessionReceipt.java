package com.voltgrid.station.domain.receipt;

import com.voltgrid.station.domain.tariff.BillCalculation;
import com.voltgrid.station.domain.tariff.RoundingPolicy;
import com.voltgrid.station.domain.tariff.SessionUsage;
import com.voltgrid.station.domain.tariff.TariffComponent;
import com.voltgrid.station.domain.tariff.TariffVersion;

import java.time.Instant;
import java.util.List;
import java.util.Objects;

/**
 * Immutable session receipt. Never edit issued history — refunds/credit notes are new linked rows later.
 * Do not label UNSETTLED receipts as paid invoices.
 */
public record SessionReceipt(
        String id,
        String organizationId,
        String receiptNumber,
        long receiptSequence,
        String stationId,
        String transactionId,
        String siteId,
        Integer evseId,
        String quoteId,
        String tariffVersionId,
        String currency,
        String timezone,
        RoundingPolicy roundingPolicy,
        ReceiptLifecycleStatus lifecycleStatus,
        ReceiptPaymentStatus paymentStatus,
        String paymentIntentId,
        List<TariffComponent> components,
        SessionUsage usage,
        BillCalculation bill,
        String adjustsReceiptId,
        Instant issuedAt,
        Instant createdAt,
        String createdBy
) {
    public SessionReceipt {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(organizationId, "organizationId");
        Objects.requireNonNull(receiptNumber, "receiptNumber");
        Objects.requireNonNull(stationId, "stationId");
        Objects.requireNonNull(transactionId, "transactionId");
        Objects.requireNonNull(tariffVersionId, "tariffVersionId");
        Objects.requireNonNull(currency, "currency");
        Objects.requireNonNull(timezone, "timezone");
        Objects.requireNonNull(roundingPolicy, "roundingPolicy");
        Objects.requireNonNull(lifecycleStatus, "lifecycleStatus");
        Objects.requireNonNull(paymentStatus, "paymentStatus");
        Objects.requireNonNull(components, "components");
        Objects.requireNonNull(usage, "usage");
        Objects.requireNonNull(bill, "bill");
        Objects.requireNonNull(createdAt, "createdAt");
        Objects.requireNonNull(createdBy, "createdBy");
        if (receiptSequence < 1) {
            throw new IllegalArgumentException("receiptSequence must be >= 1");
        }
        if (!TariffVersion.CURRENCY_LKR.equals(currency)) {
            throw new IllegalArgumentException("Only LKR currency is supported");
        }
        if (lifecycleStatus == ReceiptLifecycleStatus.ISSUED && issuedAt == null) {
            throw new IllegalArgumentException("ISSUED receipts require issuedAt");
        }
        if (lifecycleStatus == ReceiptLifecycleStatus.ISSUED
                && bill.outcome() != com.voltgrid.station.domain.tariff.BillOutcome.CALCULATED) {
            throw new IllegalArgumentException("ISSUED receipts require CALCULATED bill outcome");
        }
        if (paymentStatus == ReceiptPaymentStatus.SETTLED
                && (paymentIntentId == null || paymentIntentId.isBlank())) {
            throw new IllegalArgumentException("SETTLED receipts require paymentIntentId");
        }
        components = List.copyOf(components);
    }

    public boolean isPaidInvoiceClaim() {
        return paymentStatus == ReceiptPaymentStatus.SETTLED;
    }
}
