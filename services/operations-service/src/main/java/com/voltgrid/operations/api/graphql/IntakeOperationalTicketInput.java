package com.voltgrid.operations.api.graphql;

public record IntakeOperationalTicketInput(
        String organizationId,
        String source,
        String severity,
        String stationId,
        String transactionId,
        String connectorKey,
        String subject,
        String details,
        String idempotencyKey,
        Boolean inferFaultFromOfflineOnly
) {
}
