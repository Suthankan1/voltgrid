package com.voltgrid.station.infrastructure.persistence.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.Objects;

@Entity
@Table(name = "site_host_assignments")
public class SiteHostAssignmentEntity {

    @Id
    @Column(name = "id", nullable = false, length = 64)
    private String id;

    @Column(name = "organization_id", nullable = false, length = 64)
    private String organizationId;

    @Column(name = "site_id", nullable = false, length = 64)
    private String siteId;

    @Column(name = "user_id", nullable = false, length = 255)
    private String userId;

    @Column(name = "status", nullable = false, length = 32)
    private String status;

    @Column(name = "assigned_at", nullable = false)
    private Instant assignedAt;

    @Column(name = "revoked_at")
    private Instant revokedAt;

    @Column(name = "assigned_by", nullable = false, length = 255)
    private String assignedBy;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected SiteHostAssignmentEntity() {
    }

    public SiteHostAssignmentEntity(
            String id,
            String organizationId,
            String siteId,
            String userId,
            String status,
            Instant assignedAt,
            Instant revokedAt,
            String assignedBy,
            Instant createdAt,
            Instant updatedAt
    ) {
        this.id = Objects.requireNonNull(id, "id");
        this.organizationId = Objects.requireNonNull(organizationId, "organizationId");
        this.siteId = Objects.requireNonNull(siteId, "siteId");
        this.userId = Objects.requireNonNull(userId, "userId");
        this.status = Objects.requireNonNull(status, "status");
        this.assignedAt = Objects.requireNonNull(assignedAt, "assignedAt");
        this.revokedAt = revokedAt;
        this.assignedBy = Objects.requireNonNull(assignedBy, "assignedBy");
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt");
        this.updatedAt = Objects.requireNonNull(updatedAt, "updatedAt");
    }

    public String getId() {
        return id;
    }

    public String getOrganizationId() {
        return organizationId;
    }

    public String getSiteId() {
        return siteId;
    }

    public String getUserId() {
        return userId;
    }

    public String getStatus() {
        return status;
    }

    public Instant getAssignedAt() {
        return assignedAt;
    }

    public Instant getRevokedAt() {
        return revokedAt;
    }

    public String getAssignedBy() {
        return assignedBy;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void replaceMutableState(
            String status,
            Instant assignedAt,
            Instant revokedAt,
            String assignedBy,
            Instant updatedAt
    ) {
        this.status = Objects.requireNonNull(status, "status");
        this.assignedAt = Objects.requireNonNull(assignedAt, "assignedAt");
        this.revokedAt = revokedAt;
        this.assignedBy = Objects.requireNonNull(assignedBy, "assignedBy");
        this.updatedAt = Objects.requireNonNull(updatedAt, "updatedAt");
    }
}
