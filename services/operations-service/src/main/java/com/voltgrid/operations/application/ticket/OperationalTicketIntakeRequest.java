package com.voltgrid.operations.application.ticket;

import com.voltgrid.operations.domain.ticket.OperationalTicketSeverity;
import com.voltgrid.operations.domain.ticket.OperationalTicketSource;

public record OperationalTicketIntakeRequest(
        String organizationId,
        OperationalTicketSource source,
        OperationalTicketSeverity severity,
        String stationId,
        String transactionId,
        String connectorKey,
        String subject,
        String details,
        String ownerSubjectId,
        String idempotencyKey,
        boolean inferFaultFromOfflineOnly
) {
}
