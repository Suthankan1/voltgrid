package com.voltgrid.operations.infrastructure.persistence.maintenance;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.Objects;

@Entity
@Table(name = "maintenance_anomaly_alerts")
public class MaintenanceAnomalyAlertEntity {

    @Id
    @Column(name = "id", nullable = false, length = 64)
    private String id;

    @Column(name = "organization_id", nullable = false, length = 64)
    private String organizationId;

    @Column(name = "station_id", nullable = false, length = 255)
    private String stationId;

    @Column(name = "evse_id")
    private Integer evseId;

    @Column(name = "rule_code", nullable = false, length = 64)
    private String ruleCode;

    @Column(name = "severity", nullable = false, length = 32)
    private String severity;

    @Column(name = "evidence", nullable = false)
    private String evidence;

    @Column(name = "sample_size", nullable = false)
    private int sampleSize;

    @Column(name = "mode", nullable = false, length = 32)
    private String mode;

    @Column(name = "review_status", nullable = false, length = 32)
    private String reviewStatus;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "reviewed_at")
    private Instant reviewedAt;

    protected MaintenanceAnomalyAlertEntity() {
    }

    public MaintenanceAnomalyAlertEntity(
            String id,
            String organizationId,
            String stationId,
            Integer evseId,
            String ruleCode,
            String severity,
            String evidence,
            int sampleSize,
            String mode,
            String reviewStatus,
            Instant createdAt,
            Instant reviewedAt
    ) {
        this.id = Objects.requireNonNull(id, "id");
        this.organizationId = Objects.requireNonNull(organizationId, "organizationId");
        this.stationId = Objects.requireNonNull(stationId, "stationId");
        this.evseId = evseId;
        this.ruleCode = Objects.requireNonNull(ruleCode, "ruleCode");
        this.severity = Objects.requireNonNull(severity, "severity");
        this.evidence = Objects.requireNonNull(evidence, "evidence");
        this.sampleSize = sampleSize;
        this.mode = Objects.requireNonNull(mode, "mode");
        this.reviewStatus = Objects.requireNonNull(reviewStatus, "reviewStatus");
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt");
        this.reviewedAt = reviewedAt;
    }

    public String getId() {
        return id;
    }

    public String getOrganizationId() {
        return organizationId;
    }

    public String getStationId() {
        return stationId;
    }

    public Integer getEvseId() {
        return evseId;
    }

    public String getRuleCode() {
        return ruleCode;
    }

    public String getSeverity() {
        return severity;
    }

    public String getEvidence() {
        return evidence;
    }

    public int getSampleSize() {
        return sampleSize;
    }

    public String getMode() {
        return mode;
    }

    public String getReviewStatus() {
        return reviewStatus;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getReviewedAt() {
        return reviewedAt;
    }

    public void replaceReviewState(String reviewStatus, Instant reviewedAt) {
        this.reviewStatus = Objects.requireNonNull(reviewStatus, "reviewStatus");
        this.reviewedAt = reviewedAt;
    }
}
