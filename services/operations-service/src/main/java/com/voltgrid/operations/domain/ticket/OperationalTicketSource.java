package com.voltgrid.operations.domain.ticket;

/**
 * How a ticket entered the system (OPS-02).
 * OBSERVABILITY_ALERT is reserved; auto-intake from alerts stays disabled in this foundation.
 */
public enum OperationalTicketSource {
    CUSTOMER_COMPLAINT,
    OPERATOR_REPORT,
    OBSERVABILITY_ALERT
}
