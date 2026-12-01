package com.voltgrid.operations.infrastructure.persistence.fraud;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.Objects;

@Entity
@Table(name = "fraud_risk_flags")
public class FraudRiskFlagEntity {

    @Id
    @Column(name = "id", nullable = false, length = 64)
    private String id;

    @Column(name = "organization_id", nullable = false, length = 64)
    private String organizationId;

    @Column(name = "rule_id", nullable = false, length = 64)
    private String ruleId;

    @Column(name = "signal_type", nullable = false, length = 64)
    private String signalType;

    @Column(name = "subject_type", nullable = false, length = 32)
    private String subjectType;

    @Column(name = "subject_id", nullable = false, length = 255)
    private String subjectId;

    @Column(name = "operation_ref", nullable = false, length = 128)
    private String operationRef;

    @Column(name = "explanation", nullable = false, length = 1024)
    private String explanation;

    @Column(name = "evidence_redacted", nullable = false)
    private String evidenceRedacted;

    @Column(name = "review_status", nullable = false, length = 32)
    private String reviewStatus;

    @Column(name = "reviewer_user_id", length = 255)
    private String reviewerUserId;

    @Column(name = "review_decision", length = 32)
    private String reviewDecision;

    @Column(name = "review_note", length = 1024)
    private String reviewNote;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "reviewed_at")
    private Instant reviewedAt;

    protected FraudRiskFlagEntity() {
    }

    public FraudRiskFlagEntity(
            String id,
            String organizationId,
            String ruleId,
            String signalType,
            String subjectType,
            String subjectId,
            String operationRef,
            String explanation,
            String evidenceRedacted,
            String reviewStatus,
            String reviewerUserId,
            String reviewDecision,
            String reviewNote,
            Instant createdAt,
            Instant reviewedAt
    ) {
        this.id = Objects.requireNonNull(id, "id");
        this.organizationId = Objects.requireNonNull(organizationId, "organizationId");
        this.ruleId = Objects.requireNonNull(ruleId, "ruleId");
        this.signalType = Objects.requireNonNull(signalType, "signalType");
        this.subjectType = Objects.requireNonNull(subjectType, "subjectType");
        this.subjectId = Objects.requireNonNull(subjectId, "subjectId");
        this.operationRef = Objects.requireNonNull(operationRef, "operationRef");
        this.explanation = Objects.requireNonNull(explanation, "explanation");
        this.evidenceRedacted = Objects.requireNonNull(evidenceRedacted, "evidenceRedacted");
        this.reviewStatus = Objects.requireNonNull(reviewStatus, "reviewStatus");
        this.reviewerUserId = reviewerUserId;
        this.reviewDecision = reviewDecision;
        this.reviewNote = reviewNote;
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt");
        this.reviewedAt = reviewedAt;
    }

    public String getId() {
        return id;
    }

    public String getOrganizationId() {
        return organizationId;
    }

    public String getRuleId() {
        return ruleId;
    }

    public String getSignalType() {
        return signalType;
    }

    public String getSubjectType() {
        return subjectType;
    }

    public String getSubjectId() {
        return subjectId;
    }

    public String getOperationRef() {
        return operationRef;
    }

    public String getExplanation() {
        return explanation;
    }

    public String getEvidenceRedacted() {
        return evidenceRedacted;
    }

    public String getReviewStatus() {
        return reviewStatus;
    }

    public String getReviewerUserId() {
        return reviewerUserId;
    }

    public String getReviewDecision() {
        return reviewDecision;
    }

    public String getReviewNote() {
        return reviewNote;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getReviewedAt() {
        return reviewedAt;
    }

    public void replaceReviewState(
            String reviewStatus,
            String reviewerUserId,
            String reviewDecision,
            String reviewNote,
            Instant reviewedAt
    ) {
        this.reviewStatus = Objects.requireNonNull(reviewStatus, "reviewStatus");
        this.reviewerUserId = reviewerUserId;
        this.reviewDecision = reviewDecision;
        this.reviewNote = reviewNote;
        this.reviewedAt = reviewedAt;
    }
}
