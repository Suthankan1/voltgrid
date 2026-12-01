package com.voltgrid.station.infrastructure.persistence.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;

@Entity
@Table(name = "commissioning_cases")
public class CommissioningCaseEntity {

    @Id
    @Column(name = "id", nullable = false, length = 64)
    private String id;

    @Column(name = "organization_id", nullable = false, length = 64)
    private String organizationId;

    @Column(name = "site_id", nullable = false, length = 64)
    private String siteId;

    @Column(name = "case_key", nullable = false, length = 128)
    private String caseKey;

    @Column(name = "version", nullable = false)
    private int version;

    @Column(name = "status", nullable = false, length = 32)
    private String status;

    @Column(name = "capacity_kw", precision = 12, scale = 3)
    private BigDecimal capacityKw;

    @Column(name = "checklist_version", nullable = false, length = 64)
    private String checklistVersion;

    @Column(name = "technician_user_id", length = 255)
    private String technicianUserId;

    @Column(name = "reviewer_user_id", length = 255)
    private String reviewerUserId;

    @Column(name = "rejection_reason", length = 512)
    private String rejectionReason;

    @Column(name = "submitted_at")
    private Instant submittedAt;

    @Column(name = "reviewed_at")
    private Instant reviewedAt;

    @Column(name = "expires_at")
    private Instant expiresAt;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected CommissioningCaseEntity() {
    }

    public CommissioningCaseEntity(
            String id,
            String organizationId,
            String siteId,
            String caseKey,
            int version,
            String status,
            BigDecimal capacityKw,
            String checklistVersion,
            String technicianUserId,
            String reviewerUserId,
            String rejectionReason,
            Instant submittedAt,
            Instant reviewedAt,
            Instant expiresAt,
            Instant createdAt,
            Instant updatedAt
    ) {
        this.id = Objects.requireNonNull(id, "id");
        this.organizationId = Objects.requireNonNull(organizationId, "organizationId");
        this.siteId = Objects.requireNonNull(siteId, "siteId");
        this.caseKey = Objects.requireNonNull(caseKey, "caseKey");
        this.version = version;
        this.status = Objects.requireNonNull(status, "status");
        this.capacityKw = capacityKw;
        this.checklistVersion = Objects.requireNonNull(checklistVersion, "checklistVersion");
        this.technicianUserId = technicianUserId;
        this.reviewerUserId = reviewerUserId;
        this.rejectionReason = rejectionReason;
        this.submittedAt = submittedAt;
        this.reviewedAt = reviewedAt;
        this.expiresAt = expiresAt;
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

    public String getCaseKey() {
        return caseKey;
    }

    public int getVersion() {
        return version;
    }

    public String getStatus() {
        return status;
    }

    public BigDecimal getCapacityKw() {
        return capacityKw;
    }

    public String getChecklistVersion() {
        return checklistVersion;
    }

    public String getTechnicianUserId() {
        return technicianUserId;
    }

    public String getReviewerUserId() {
        return reviewerUserId;
    }

    public String getRejectionReason() {
        return rejectionReason;
    }

    public Instant getSubmittedAt() {
        return submittedAt;
    }

    public Instant getReviewedAt() {
        return reviewedAt;
    }

    public Instant getExpiresAt() {
        return expiresAt;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void replaceMutableState(
            String status,
            BigDecimal capacityKw,
            String checklistVersion,
            String technicianUserId,
            String reviewerUserId,
            String rejectionReason,
            Instant submittedAt,
            Instant reviewedAt,
            Instant expiresAt,
            Instant updatedAt
    ) {
        this.status = Objects.requireNonNull(status, "status");
        this.capacityKw = capacityKw;
        this.checklistVersion = Objects.requireNonNull(checklistVersion, "checklistVersion");
        this.technicianUserId = technicianUserId;
        this.reviewerUserId = reviewerUserId;
        this.rejectionReason = rejectionReason;
        this.submittedAt = submittedAt;
        this.reviewedAt = reviewedAt;
        this.expiresAt = expiresAt;
        this.updatedAt = Objects.requireNonNull(updatedAt, "updatedAt");
    }
}
