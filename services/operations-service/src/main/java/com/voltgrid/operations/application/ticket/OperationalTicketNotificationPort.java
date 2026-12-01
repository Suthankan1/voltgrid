package com.voltgrid.operations.application.ticket;

import com.voltgrid.operations.domain.ticket.OperationalTicket;

/**
 * Escalation / notification hooks for OPS-02 / OPS-03. Disabled by default in foundation.
 */
public interface OperationalTicketNotificationPort {

    void onTicketCreated(OperationalTicket ticket);

    void onTicketTransitioned(OperationalTicket ticket, String fromStatus, String toStatus);
}
