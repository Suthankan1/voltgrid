package com.voltgrid.operations.infrastructure.persistence.ticket;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.Objects;

@Entity
@Table(name = "operational_ticket_transitions")
public class OperationalTicketTransitionEntity {

    @Id
    @Column(name = "id", nullable = false, length = 64)
    private String id;

    @Column(name = "ticket_id", nullable = false, length = 64)
    private String ticketId;

    @Column(name = "organization_id", nullable = false, length = 64)
    private String organizationId;

    @Column(name = "from_status", length = 32)
    private String fromStatus;

    @Column(name = "to_status", nullable = false, length = 32)
    private String toStatus;

    @Column(name = "actor_subject_id", nullable = false, length = 255)
    private String actorSubjectId;

    @Column(name = "note")
    private String note;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected OperationalTicketTransitionEntity() {
    }

    public OperationalTicketTransitionEntity(
            String id,
            String ticketId,
            String organizationId,
            String fromStatus,
            String toStatus,
            String actorSubjectId,
            String note,
            Instant createdAt
    ) {
        this.id = Objects.requireNonNull(id, "id");
        this.ticketId = Objects.requireNonNull(ticketId, "ticketId");
        this.organizationId = Objects.requireNonNull(organizationId, "organizationId");
        this.fromStatus = fromStatus;
        this.toStatus = Objects.requireNonNull(toStatus, "toStatus");
        this.actorSubjectId = Objects.requireNonNull(actorSubjectId, "actorSubjectId");
        this.note = note;
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt");
    }

    public String getId() {
        return id;
    }

    public String getTicketId() {
        return ticketId;
    }

    public String getOrganizationId() {
        return organizationId;
    }

    public String getFromStatus() {
        return fromStatus;
    }

    public String getToStatus() {
        return toStatus;
    }

    public String getActorSubjectId() {
        return actorSubjectId;
    }

    public String getNote() {
        return note;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
