package com.voltgrid.station.infrastructure.persistence.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "compliance_authority_records")
public class ComplianceAuthorityRecordEntity {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private String id;

    @Column(name = "organization_id", nullable = false)
    private String organizationId;

    @Column(name = "site_id")
    private String siteId;

    @Column(name = "station_id")
    private String stationId;

    @Column(name = "authority_type", nullable = false)
    private String authorityType;

    @Column(name = "issuer", nullable = false)
    private String issuer;

    @Column(name = "evidence_reference", nullable = false)
    private String evidenceReference;

    @Column(name = "legal_source_id", nullable = false)
    private String legalSourceId;

    @Column(name = "effective_from", nullable = false)
    private Instant effectiveFrom;

    @Column(name = "expires_at")
    private Instant expiresAt;

    @Column(name = "review_status", nullable = false)
    private String reviewStatus;

    @Column(name = "reviewer_id")
    private String reviewerId;

    @Column(name = "version", nullable = false)
    private int version;

    @Column(name = "supersedes_id")
    private String supersedesId;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected ComplianceAuthorityRecordEntity() {}

    public ComplianceAuthorityRecordEntity(
            String id,
            String organizationId,
            String siteId,
            String stationId,
            String authorityType,
            String issuer,
            String evidenceReference,
            String legalSourceId,
            Instant effectiveFrom,
            Instant expiresAt,
            String reviewStatus,
            String reviewerId,
            int version,
            String supersedesId
    ) {
        this.id = id;
        this.organizationId = organizationId;
        this.siteId = siteId;
        this.stationId = stationId;
        this.authorityType = authorityType;
        this.issuer = issuer;
        this.evidenceReference = evidenceReference;
        this.legalSourceId = legalSourceId;
        this.effectiveFrom = effectiveFrom;
        this.expiresAt = expiresAt;
        this.reviewStatus = reviewStatus;
        this.reviewerId = reviewerId;
        this.version = version;
        this.supersedesId = supersedesId;
        this.createdAt = Instant.now();
    }

    public String getId() { return id; }
    public String getOrganizationId() { return organizationId; }
    public String getSiteId() { return siteId; }
    public String getStationId() { return stationId; }
    public String getAuthorityType() { return authorityType; }
    public String getIssuer() { return issuer; }
    public String getEvidenceReference() { return evidenceReference; }
    public String getLegalSourceId() { return legalSourceId; }
    public Instant getEffectiveFrom() { return effectiveFrom; }
    public Instant getExpiresAt() { return expiresAt; }
    public String getReviewStatus() { return reviewStatus; }
    public String getReviewerId() { return reviewerId; }
    public int getVersion() { return version; }
    public String getSupersedesId() { return supersedesId; }
    public Instant getCreatedAt() { return createdAt; }
}
