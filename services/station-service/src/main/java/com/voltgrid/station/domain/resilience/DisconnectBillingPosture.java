package com.voltgrid.station.domain.resilience;

/**
 * Billing posture while station connectivity is lost (OPS-05).
 * Never invent a successful settled charge from a disconnect alone.
 */
public enum DisconnectBillingPosture {
    /** No definitive bill; operator/driver must treat totals as uncertain. */
    NO_DEFINITIVE_BILLING,
    /** Eligible to open a PAY-06 reconciliation discrepancy when a session id is known. */
    QUEUE_RECONCILIATION_CANDIDATE
}
