package com.voltgrid.station.api.graphql;

import com.voltgrid.station.domain.history.DriverChargingHistoryReceiptSummary;

import java.math.BigDecimal;

public record DriverChargingHistoryReceiptView(
        boolean missingReceipt,
        String receiptId,
        String receiptNumber,
        String lifecycleStatus,
        String paymentStatus,
        BigDecimal totalLkr,
        boolean paidInvoiceClaim
) {
    public static DriverChargingHistoryReceiptView from(DriverChargingHistoryReceiptSummary receipt) {
        return new DriverChargingHistoryReceiptView(
                receipt.missingReceipt(),
                receipt.receiptId(),
                receipt.receiptNumber(),
                receipt.lifecycleStatus() == null ? null : receipt.lifecycleStatus().name(),
                receipt.paymentStatus() == null ? null : receipt.paymentStatus().name(),
                receipt.totalLkr(),
                receipt.paidInvoiceClaim()
        );
    }
}
