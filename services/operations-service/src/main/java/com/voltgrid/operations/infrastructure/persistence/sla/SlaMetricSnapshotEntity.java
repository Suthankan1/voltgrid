package com.voltgrid.operations.infrastructure.persistence.sla;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.Objects;

@Entity
@Table(name = "sla_metric_snapshots")
public class SlaMetricSnapshotEntity {

    @Id
    @Column(name = "id", nullable = false, length = 64)
    private String id;

    @Column(name = "organization_id", nullable = false, length = 64)
    private String organizationId;

    @Column(name = "window_id", nullable = false, length = 64)
    private String windowId;

    @Column(name = "metric_type", nullable = false, length = 64)
    private String metricType;

    @Column(name = "numerator", nullable = false)
    private long numerator;

    @Column(name = "denominator", nullable = false)
    private long denominator;

    @Column(name = "ratio_bps")
    private Integer ratioBps;

    @Column(name = "sample_size", nullable = false)
    private int sampleSize;

    @Column(name = "insufficient_data", nullable = false)
    private boolean insufficientData;

    @Column(name = "provenance", nullable = false)
    private String provenance;

    @Column(name = "computed_at", nullable = false)
    private Instant computedAt;

    protected SlaMetricSnapshotEntity() {
    }

    public SlaMetricSnapshotEntity(
            String id,
            String organizationId,
            String windowId,
            String metricType,
            long numerator,
            long denominator,
            Integer ratioBps,
            int sampleSize,
            boolean insufficientData,
            String provenance,
            Instant computedAt
    ) {
        this.id = Objects.requireNonNull(id, "id");
        this.organizationId = Objects.requireNonNull(organizationId, "organizationId");
        this.windowId = Objects.requireNonNull(windowId, "windowId");
        this.metricType = Objects.requireNonNull(metricType, "metricType");
        this.numerator = numerator;
        this.denominator = denominator;
        this.ratioBps = ratioBps;
        this.sampleSize = sampleSize;
        this.insufficientData = insufficientData;
        this.provenance = Objects.requireNonNull(provenance, "provenance");
        this.computedAt = Objects.requireNonNull(computedAt, "computedAt");
    }

    public String getId() {
        return id;
    }

    public String getOrganizationId() {
        return organizationId;
    }

    public String getWindowId() {
        return windowId;
    }

    public String getMetricType() {
        return metricType;
    }

    public long getNumerator() {
        return numerator;
    }

    public long getDenominator() {
        return denominator;
    }

    public Integer getRatioBps() {
        return ratioBps;
    }

    public int getSampleSize() {
        return sampleSize;
    }

    public boolean isInsufficientData() {
        return insufficientData;
    }

    public String getProvenance() {
        return provenance;
    }

    public Instant getComputedAt() {
        return computedAt;
    }

    public void replaceSnapshot(
            long numerator,
            long denominator,
            Integer ratioBps,
            int sampleSize,
            boolean insufficientData,
            String provenance,
            Instant computedAt
    ) {
        this.numerator = numerator;
        this.denominator = denominator;
        this.ratioBps = ratioBps;
        this.sampleSize = sampleSize;
        this.insufficientData = insufficientData;
        this.provenance = Objects.requireNonNull(provenance, "provenance");
        this.computedAt = Objects.requireNonNull(computedAt, "computedAt");
    }
}
