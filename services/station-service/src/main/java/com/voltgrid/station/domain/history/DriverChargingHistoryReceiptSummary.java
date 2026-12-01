package com.voltgrid.station.domain.history;

import com.voltgrid.station.domain.receipt.ReceiptLifecycleStatus;
import com.voltgrid.station.domain.receipt.ReceiptPaymentStatus;

import java.math.BigDecimal;

/**
 * Receipt join for history. Totals only from issued receipt rows — never invented.
 * UNSETTLED must not be presented as a paid invoice.
 */
public record DriverChargingHistoryReceiptSummary(
        boolean missingReceipt,
        String receiptId,
        String receiptNumber,
        ReceiptLifecycleStatus lifecycleStatus,
        ReceiptPaymentStatus paymentStatus,
        BigDecimal totalLkr,
        boolean paidInvoiceClaim
) {
    public static DriverChargingHistoryReceiptSummary missing() {
        return new DriverChargingHistoryReceiptSummary(
                true, null, null, null, null, null, false
        );
    }
}
