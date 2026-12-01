package com.voltgrid.operations.application.complaint;

import com.voltgrid.operations.domain.ticket.OperationalTicketStatus;

public record ComplaintIntakeResult(
        String ticketId,
        String referenceCode,
        OperationalTicketStatus status,
        boolean slaTimersEnabled,
        boolean messagingEnabled
) {
}
