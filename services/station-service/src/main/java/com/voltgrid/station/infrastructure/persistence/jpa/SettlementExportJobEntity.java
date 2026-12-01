package com.voltgrid.station.infrastructure.persistence.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.Objects;

@Entity
@Table(name = "settlement_export_jobs")
public class SettlementExportJobEntity {

    @Id
    @Column(name = "id", nullable = false, length = 64)
    private String id;

    @Column(name = "organization_id", nullable = false, length = 64)
    private String organizationId;

    @Column(name = "snapshot_id", nullable = false, length = 64)
    private String snapshotId;

    @Column(name = "format", nullable = false, length = 16)
    private String format;

    @Column(name = "status", nullable = false, length = 32)
    private String status;

    @Column(name = "row_count", nullable = false)
    private int rowCount;

    @Column(name = "content_sha256", length = 64)
    private String contentSha256;

    @Column(name = "created_by", nullable = false, length = 255)
    private String createdBy;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected SettlementExportJobEntity() {
    }

    public SettlementExportJobEntity(
            String id,
            String organizationId,
            String snapshotId,
            String format,
            String status,
            int rowCount,
            String contentSha256,
            String createdBy,
            Instant createdAt
    ) {
        this.id = Objects.requireNonNull(id, "id");
        this.organizationId = Objects.requireNonNull(organizationId, "organizationId");
        this.snapshotId = Objects.requireNonNull(snapshotId, "snapshotId");
        this.format = Objects.requireNonNull(format, "format");
        this.status = Objects.requireNonNull(status, "status");
        this.rowCount = rowCount;
        this.contentSha256 = contentSha256;
        this.createdBy = Objects.requireNonNull(createdBy, "createdBy");
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt");
    }

    public String getId() {
        return id;
    }

    public String getOrganizationId() {
        return organizationId;
    }

    public String getSnapshotId() {
        return snapshotId;
    }

    public String getFormat() {
        return format;
    }

    public String getStatus() {
        return status;
    }

    public int getRowCount() {
        return rowCount;
    }

    public String getContentSha256() {
        return contentSha256;
    }

    public String getCreatedBy() {
        return createdBy;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
