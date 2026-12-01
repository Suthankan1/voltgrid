package com.voltgrid.operations.infrastructure.persistence.ticket;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.Objects;

@Entity
@Table(name = "operational_tickets")
public class OperationalTicketEntity {

    @Id
    @Column(name = "id", nullable = false, length = 64)
    private String id;

    @Column(name = "organization_id", nullable = false, length = 64)
    private String organizationId;

    @Column(name = "reference_code", nullable = false, length = 64)
    private String referenceCode;

    @Column(name = "source", nullable = false, length = 64)
    private String source;

    @Column(name = "severity", nullable = false, length = 32)
    private String severity;

    @Column(name = "status", nullable = false, length = 32)
    private String status;

    @Column(name = "station_id", length = 255)
    private String stationId;

    @Column(name = "transaction_id", length = 255)
    private String transactionId;

    @Column(name = "connector_key", length = 64)
    private String connectorKey;

    @Column(name = "subject", nullable = false, length = 255)
    private String subject;

    @Column(name = "details")
    private String details;

    @Column(name = "owner_subject_id", nullable = false, length = 255)
    private String ownerSubjectId;

    @Column(name = "assignee_subject_id", length = 255)
    private String assigneeSubjectId;

    @Column(name = "idempotency_key", nullable = false, length = 128)
    private String idempotencyKey;

    @Column(name = "version", nullable = false)
    private long version;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Column(name = "resolved_at")
    private Instant resolvedAt;

    @Column(name = "closed_at")
    private Instant closedAt;

    protected OperationalTicketEntity() {
    }

    public OperationalTicketEntity(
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
            String idempotencyKey,
            long version,
            Instant createdAt,
            Instant updatedAt,
            Instant resolvedAt,
            Instant closedAt
    ) {
        this.id = Objects.requireNonNull(id, "id");
        this.organizationId = Objects.requireNonNull(organizationId, "organizationId");
        this.referenceCode = Objects.requireNonNull(referenceCode, "referenceCode");
        this.source = Objects.requireNonNull(source, "source");
        this.severity = Objects.requireNonNull(severity, "severity");
        this.status = Objects.requireNonNull(status, "status");
        this.stationId = stationId;
        this.transactionId = transactionId;
        this.connectorKey = connectorKey;
        this.subject = Objects.requireNonNull(subject, "subject");
        this.details = details;
        this.ownerSubjectId = Objects.requireNonNull(ownerSubjectId, "ownerSubjectId");
        this.assigneeSubjectId = assigneeSubjectId;
        this.idempotencyKey = Objects.requireNonNull(idempotencyKey, "idempotencyKey");
        this.version = version;
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt");
        this.updatedAt = Objects.requireNonNull(updatedAt, "updatedAt");
        this.resolvedAt = resolvedAt;
        this.closedAt = closedAt;
    }

    public String getId() {
        return id;
    }

    public String getOrganizationId() {
        return organizationId;
    }

    public String getReferenceCode() {
        return referenceCode;
    }

    public String getSource() {
        return source;
    }

    public String getSeverity() {
        return severity;
    }

    public String getStatus() {
        return status;
    }

    public String getStationId() {
        return stationId;
    }

    public String getTransactionId() {
        return transactionId;
    }

    public String getConnectorKey() {
        return connectorKey;
    }

    public String getSubject() {
        return subject;
    }

    public String getDetails() {
        return details;
    }

    public String getOwnerSubjectId() {
        return ownerSubjectId;
    }

    public String getAssigneeSubjectId() {
        return assigneeSubjectId;
    }

    public String getIdempotencyKey() {
        return idempotencyKey;
    }

    public long getVersion() {
        return version;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public Instant getResolvedAt() {
        return resolvedAt;
    }

    public Instant getClosedAt() {
        return closedAt;
    }

    public void applyTransitionState(
            String status,
            String assigneeSubjectId,
            long version,
            Instant updatedAt,
            Instant resolvedAt,
            Instant closedAt
    ) {
        this.status = Objects.requireNonNull(status, "status");
        this.assigneeSubjectId = assigneeSubjectId;
        this.version = version;
        this.updatedAt = Objects.requireNonNull(updatedAt, "updatedAt");
        this.resolvedAt = resolvedAt;
        this.closedAt = closedAt;
    }
}
