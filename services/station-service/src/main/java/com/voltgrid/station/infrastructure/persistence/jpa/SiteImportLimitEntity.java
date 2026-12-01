package com.voltgrid.station.infrastructure.persistence.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.Objects;

@Entity
@Table(name = "site_import_limits")
public class SiteImportLimitEntity {

    @Id
    @Column(name = "id", nullable = false, length = 64)
    private String id;

    @Column(name = "organization_id", nullable = false, length = 64)
    private String organizationId;

    @Column(name = "site_id", nullable = false, length = 64)
    private String siteId;

    @Column(name = "version", nullable = false)
    private int version;

    @Column(name = "limit_amps", nullable = false)
    private int limitAmps;

    @Column(name = "phase_count", nullable = false)
    private int phaseCount;

    @Column(name = "source", nullable = false)
    private String source;

    @Column(name = "approved_by", nullable = false)
    private String approvedBy;

    @Column(name = "effective_from", nullable = false)
    private Instant effectiveFrom;

    @Column(name = "effective_to")
    private Instant effectiveTo;

    @Column(name = "status", nullable = false, length = 32)
    private String status;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected SiteImportLimitEntity() {
    }

    public SiteImportLimitEntity(
            String id,
            String organizationId,
            String siteId,
            int version,
            int limitAmps,
            int phaseCount,
            String source,
            String approvedBy,
            Instant effectiveFrom,
            Instant effectiveTo,
            String status,
            Instant createdAt
    ) {
        this.id = Objects.requireNonNull(id, "id");
        this.organizationId = Objects.requireNonNull(organizationId, "organizationId");
        this.siteId = Objects.requireNonNull(siteId, "siteId");
        this.version = version;
        this.limitAmps = limitAmps;
        this.phaseCount = phaseCount;
        this.source = Objects.requireNonNull(source, "source");
        this.approvedBy = Objects.requireNonNull(approvedBy, "approvedBy");
        this.effectiveFrom = Objects.requireNonNull(effectiveFrom, "effectiveFrom");
        this.effectiveTo = effectiveTo;
        this.status = Objects.requireNonNull(status, "status");
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt");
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

    public int getVersion() {
        return version;
    }

    public int getLimitAmps() {
        return limitAmps;
    }

    public int getPhaseCount() {
        return phaseCount;
    }

    public String getSource() {
        return source;
    }

    public String getApprovedBy() {
        return approvedBy;
    }

    public Instant getEffectiveFrom() {
        return effectiveFrom;
    }

    public Instant getEffectiveTo() {
        return effectiveTo;
    }

    public String getStatus() {
        return status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void replaceMutableState(
            int limitAmps,
            int phaseCount,
            String source,
            String approvedBy,
            Instant effectiveFrom,
            Instant effectiveTo,
            String status
    ) {
        this.limitAmps = limitAmps;
        this.phaseCount = phaseCount;
        this.source = Objects.requireNonNull(source, "source");
        this.approvedBy = Objects.requireNonNull(approvedBy, "approvedBy");
        this.effectiveFrom = Objects.requireNonNull(effectiveFrom, "effectiveFrom");
        this.effectiveTo = effectiveTo;
        this.status = Objects.requireNonNull(status, "status");
    }
}
