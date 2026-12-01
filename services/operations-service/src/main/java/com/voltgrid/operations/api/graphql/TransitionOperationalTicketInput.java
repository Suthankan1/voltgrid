package com.voltgrid.operations.api.graphql;

public record TransitionOperationalTicketInput(
        String organizationId,
        String ticketId,
        String assigneeSubjectId,
        String note,
        Integer expectedVersion
) {
}
