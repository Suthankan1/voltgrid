package com.voltgrid.station.domain.reconciliation;

public enum DiscrepancyType {
    AMOUNT_MISMATCH,
    CURRENCY_MISMATCH,
    MISSING_RECEIPT,
    DUPLICATE_PROVIDER_EVENT,
    INCOMPLETE_SESSION,
    PROVIDER_OUTAGE
}
