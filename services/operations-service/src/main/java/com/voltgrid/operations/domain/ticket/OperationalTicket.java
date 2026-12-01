package com.voltgrid.operations.domain.ticket;

import java.time.Instant;
import java.util.Objects;

/**
 * Tenant-scoped operational ticket. Incident state is independent of station online/offline.
 */
public record OperationalTicket(
        String id,
        String organizationId,
        String referenceCode,
        OperationalTicketSource source,
        OperationalTicketSeverity severity,
        OperationalTicketStatus status,
        String stationId,
        String transactionId,
        String connectorKey,
        String subject,
        String details,
        String ownerSubjectId,
        String assigneeSubjectId,
        String idempotencyKey,
        long version,
        Instant createdAt,
        Instant updatedAt,
        Instant resolvedAt,
        Instant closedAt
) {
    public OperationalTicket {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(organizationId, "organizationId");
        Objects.requireNonNull(referenceCode, "referenceCode");
        Objects.requireNonNull(source, "source");
        Objects.requireNonNull(severity, "severity");
        Objects.requireNonNull(status, "status");
        Objects.requireNonNull(subject, "subject");
        Objects.requireNonNull(ownerSubjectId, "ownerSubjectId");
        Objects.requireNonNull(idempotencyKey, "idempotencyKey");
        Objects.requireNonNull(createdAt, "createdAt");
        Objects.requireNonNull(updatedAt, "updatedAt");
        if (organizationId.isBlank() || subject.isBlank() || ownerSubjectId.isBlank() || idempotencyKey.isBlank()) {
            throw new IllegalArgumentException("organizationId, subject, ownerSubjectId, idempotencyKey must be non-blank");
        }
    }

    public OperationalTicket withTransition(
            OperationalTicketStatus nextStatus,
            String assigneeSubjectId,
            Instant now,
            Instant resolvedAt,
            Instant closedAt
    ) {
        return new OperationalTicket(
                id,
                organizationId,
                referenceCode,
                source,
                severity,
                nextStatus,
                stationId,
                transactionId,
                connectorKey,
                subject,
                details,
                ownerSubjectId,
                assigneeSubjectId,
                idempotencyKey,
                version + 1,
                createdAt,
                now,
                resolvedAt,
                closedAt
        );
    }
}
