package com.voltgrid.station.domain.receipt;

/**
 * PENDING = missing/disputed inputs (never a fabricated final total).
 * ISSUED = immutable final receipt for a billed session.
 */
public enum ReceiptLifecycleStatus {
    PENDING,
    ISSUED
}
