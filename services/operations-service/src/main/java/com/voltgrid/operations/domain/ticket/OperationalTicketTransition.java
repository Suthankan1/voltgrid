package com.voltgrid.operations.domain.ticket;

import java.time.Instant;
import java.util.Objects;

public record OperationalTicketTransition(
        String id,
        String ticketId,
        String organizationId,
        OperationalTicketStatus fromStatus,
        OperationalTicketStatus toStatus,
        String actorSubjectId,
        String note,
        Instant createdAt
) {
    public OperationalTicketTransition {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(ticketId, "ticketId");
        Objects.requireNonNull(organizationId, "organizationId");
        Objects.requireNonNull(toStatus, "toStatus");
        Objects.requireNonNull(actorSubjectId, "actorSubjectId");
        Objects.requireNonNull(createdAt, "createdAt");
    }
}
