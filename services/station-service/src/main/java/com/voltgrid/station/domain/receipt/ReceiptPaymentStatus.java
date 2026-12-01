package com.voltgrid.station.domain.receipt;

/**
 * Payment capture is out of scope for this foundation. Issuance always starts UNSETTLED;
 * SETTLED is reserved for a future licensed-gateway path and must not be inferred.
 */
public enum ReceiptPaymentStatus {
    UNSETTLED,
    FAILED_CAPTURE,
    SETTLED
}
