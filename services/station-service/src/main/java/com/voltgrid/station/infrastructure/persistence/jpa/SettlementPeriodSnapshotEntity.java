package com.voltgrid.station.infrastructure.persistence.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.Objects;

@Entity
@Table(name = "settlement_period_snapshots")
public class SettlementPeriodSnapshotEntity {

    @Id
    @Column(name = "id", nullable = false, length = 64)
    private String id;

    @Column(name = "organization_id", nullable = false, length = 64)
    private String organizationId;

    @Column(name = "scope_type", nullable = false, length = 32)
    private String scopeType;

    @Column(name = "scope_id", length = 64)
    private String scopeId;

    @Column(name = "period_start", nullable = false)
    private Instant periodStart;

    @Column(name = "period_end", nullable = false)
    private Instant periodEnd;

    @Column(name = "currency", nullable = false, length = 3)
    private String currency;

    @Column(name = "gross_minor", nullable = false)
    private long grossMinor;

    @Column(name = "refund_minor", nullable = false)
    private long refundMinor;

    @Column(name = "fee_minor", nullable = false)
    private long feeMinor;

    @Column(name = "net_minor", nullable = false)
    private long netMinor;

    @Column(name = "source_entry_count", nullable = false)
    private int sourceEntryCount;

    @Column(name = "missing_source_count", nullable = false)
    private int missingSourceCount;

    @Column(name = "status", nullable = false, length = 32)
    private String status;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "closed_at")
    private Instant closedAt;

    protected SettlementPeriodSnapshotEntity() {
    }

    public SettlementPeriodSnapshotEntity(
            String id,
            String organizationId,
            String scopeType,
            String scopeId,
            Instant periodStart,
            Instant periodEnd,
            String currency,
            long grossMinor,
            long refundMinor,
            long feeMinor,
            long netMinor,
            int sourceEntryCount,
            int missingSourceCount,
            String status,
            Instant createdAt,
            Instant closedAt
    ) {
        this.id = Objects.requireNonNull(id, "id");
        this.organizationId = Objects.requireNonNull(organizationId, "organizationId");
        this.scopeType = Objects.requireNonNull(scopeType, "scopeType");
        this.scopeId = scopeId;
        this.periodStart = Objects.requireNonNull(periodStart, "periodStart");
        this.periodEnd = Objects.requireNonNull(periodEnd, "periodEnd");
        this.currency = Objects.requireNonNull(currency, "currency");
        this.grossMinor = grossMinor;
        this.refundMinor = refundMinor;
        this.feeMinor = feeMinor;
        this.netMinor = netMinor;
        this.sourceEntryCount = sourceEntryCount;
        this.missingSourceCount = missingSourceCount;
        this.status = Objects.requireNonNull(status, "status");
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt");
        this.closedAt = closedAt;
    }

    public String getId() {
        return id;
    }

    public String getOrganizationId() {
        return organizationId;
    }

    public String getScopeType() {
        return scopeType;
    }

    public String getScopeId() {
        return scopeId;
    }

    public Instant getPeriodStart() {
        return periodStart;
    }

    public Instant getPeriodEnd() {
        return periodEnd;
    }

    public String getCurrency() {
        return currency;
    }

    public long getGrossMinor() {
        return grossMinor;
    }

    public long getRefundMinor() {
        return refundMinor;
    }

    public long getFeeMinor() {
        return feeMinor;
    }

    public long getNetMinor() {
        return netMinor;
    }

    public int getSourceEntryCount() {
        return sourceEntryCount;
    }

    public int getMissingSourceCount() {
        return missingSourceCount;
    }

    public String getStatus() {
        return status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getClosedAt() {
        return closedAt;
    }

    public void replaceMutableState(String status, Instant closedAt) {
        this.status = Objects.requireNonNull(status, "status");
        this.closedAt = closedAt;
    }
}
