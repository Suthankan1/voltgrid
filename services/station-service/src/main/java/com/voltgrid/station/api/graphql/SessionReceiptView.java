package com.voltgrid.station.api.graphql;

import com.voltgrid.station.domain.receipt.SessionReceipt;

import java.math.BigDecimal;

/**
 * PAY-05 GraphQL projection. Never invents SETTLED / paid-invoice claims for UNSETTLED receipts.
 */
public record SessionReceiptView(
        String id,
        String organizationId,
        String receiptNumber,
        int receiptSequence,
        String stationId,
        String transactionId,
        String siteId,
        Integer evseId,
        String quoteId,
        String tariffVersionId,
        String currency,
        String timezone,
        String lifecycleStatus,
        String paymentStatus,
        String paymentIntentId,
        String billOutcome,
        String reviewReason,
        BigDecimal subtotalLkr,
        BigDecimal taxTotalLkr,
        BigDecimal totalLkr,
        BigDecimal energyKwh,
        BigDecimal durationMinutes,
        BigDecimal idleMinutes,
        String meterQuality,
        String issuedAt,
        String createdAt,
        String createdBy,
        boolean paidInvoiceClaim,
        boolean paymentCaptureEnabled
) {
    public static SessionReceiptView from(SessionReceipt receipt) {
        return new SessionReceiptView(
                receipt.id(),
                receipt.organizationId(),
                receipt.receiptNumber(),
                Math.toIntExact(receipt.receiptSequence()),
                receipt.stationId(),
                receipt.transactionId(),
                receipt.siteId(),
                receipt.evseId(),
                receipt.quoteId(),
                receipt.tariffVersionId(),
                receipt.currency(),
                receipt.timezone(),
                receipt.lifecycleStatus().name(),
                receipt.paymentStatus().name(),
                receipt.paymentIntentId(),
                receipt.bill().outcome().name(),
                receipt.bill().reviewReason(),
                receipt.bill().subtotalLkr(),
                receipt.bill().taxTotalLkr(),
                receipt.bill().totalLkr(),
                receipt.usage().energyKwh(),
                receipt.usage().durationMinutes(),
                receipt.usage().idleMinutes(),
                receipt.usage().meterQuality().name(),
                receipt.issuedAt() == null ? null : receipt.issuedAt().toString(),
                receipt.createdAt().toString(),
                receipt.createdBy(),
                receipt.isPaidInvoiceClaim(),
                false
        );
    }
}
