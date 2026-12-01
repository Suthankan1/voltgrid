package com.voltgrid.station.infrastructure.persistence.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.Objects;

@Entity
@Table(name = "commissioning_evidence")
public class CommissioningEvidenceEntity {

    @Id
    @Column(name = "id", nullable = false, length = 64)
    private String id;

    @Column(name = "case_id", nullable = false, length = 64)
    private String caseId;

    @Column(name = "evidence_type", nullable = false, length = 64)
    private String evidenceType;

    @Column(name = "reference_uri", nullable = false, length = 1024)
    private String referenceUri;

    @Column(name = "content_sha256", length = 64)
    private String contentSha256;

    @Column(name = "recorded_by", nullable = false, length = 255)
    private String recordedBy;

    @Column(name = "recorded_at", nullable = false)
    private Instant recordedAt;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected CommissioningEvidenceEntity() {
    }

    public CommissioningEvidenceEntity(
            String id,
            String caseId,
            String evidenceType,
            String referenceUri,
            String contentSha256,
            String recordedBy,
            Instant recordedAt,
            Instant createdAt
    ) {
        this.id = Objects.requireNonNull(id, "id");
        this.caseId = Objects.requireNonNull(caseId, "caseId");
        this.evidenceType = Objects.requireNonNull(evidenceType, "evidenceType");
        this.referenceUri = Objects.requireNonNull(referenceUri, "referenceUri");
        this.contentSha256 = contentSha256;
        this.recordedBy = Objects.requireNonNull(recordedBy, "recordedBy");
        this.recordedAt = Objects.requireNonNull(recordedAt, "recordedAt");
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt");
    }

    public String getId() {
        return id;
    }

    public String getCaseId() {
        return caseId;
    }

    public String getEvidenceType() {
        return evidenceType;
    }

    public String getReferenceUri() {
        return referenceUri;
    }

    public String getContentSha256() {
        return contentSha256;
    }

    public String getRecordedBy() {
        return recordedBy;
    }

    public Instant getRecordedAt() {
        return recordedAt;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void replaceReference(
            String id,
            String referenceUri,
            String contentSha256,
            String recordedBy,
            Instant recordedAt
    ) {
        this.id = Objects.requireNonNull(id, "id");
        this.referenceUri = Objects.requireNonNull(referenceUri, "referenceUri");
        this.contentSha256 = contentSha256;
        this.recordedBy = Objects.requireNonNull(recordedBy, "recordedBy");
        this.recordedAt = Objects.requireNonNull(recordedAt, "recordedAt");
    }
}
