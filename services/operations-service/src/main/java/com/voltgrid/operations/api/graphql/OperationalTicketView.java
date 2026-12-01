package com.voltgrid.operations.api.graphql;

import com.voltgrid.operations.application.ticket.OperationalTicketIntakeService;
import com.voltgrid.operations.domain.ticket.OperationalTicket;

/**
 * OPS-02 GraphQL ticket view. Partner bridge mode is always reported DISABLED.
 */
public record OperationalTicketView(
        String id,
        String organizationId,
        String referenceCode,
        String source,
        String severity,
        String status,
        String stationId,
        String transactionId,
        String connectorKey,
        String subject,
        String details,
        String ownerSubjectId,
        String assigneeSubjectId,
        int version,
        String createdAt,
        String updatedAt,
        String resolvedAt,
        String closedAt,
        String partnerIntegrationMode
) {
    public static OperationalTicketView from(OperationalTicket ticket) {
        return new OperationalTicketView(
                ticket.id(),
                ticket.organizationId(),
                ticket.referenceCode(),
                ticket.source().name(),
                ticket.severity().name(),
                ticket.status().name(),
                ticket.stationId(),
                ticket.transactionId(),
                ticket.connectorKey(),
                ticket.subject(),
                ticket.details(),
                ticket.ownerSubjectId(),
                ticket.assigneeSubjectId(),
                Math.toIntExact(ticket.version()),
                ticket.createdAt().toString(),
                ticket.updatedAt().toString(),
                ticket.resolvedAt() != null ? ticket.resolvedAt().toString() : null,
                ticket.closedAt() != null ? ticket.closedAt().toString() : null,
                OperationalTicketIntakeService.PARTNER_INTEGRATION_MODE.name()
        );
    }
}
