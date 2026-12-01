package com.voltgrid.station.infrastructure.persistence.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "tariff_quote_snapshots")
public class TariffQuoteSnapshotEntity {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private String id;

    @Column(name = "organization_id", nullable = false, updatable = false)
    private String organizationId;

    @Column(name = "site_id", updatable = false)
    private String siteId;

    @Column(name = "station_id", updatable = false)
    private String stationId;

    @Column(name = "evse_id", updatable = false)
    private Integer evseId;

    @Column(name = "tariff_version_id", nullable = false, updatable = false)
    private String tariffVersionId;

    @Column(name = "quoted_at", nullable = false, updatable = false)
    private Instant quotedAt;

    @Column(name = "timezone", nullable = false, updatable = false)
    private String timezone;

    @Column(name = "currency", nullable = false, updatable = false)
    private String currency;

    @Column(name = "rounding_policy", nullable = false, updatable = false)
    private String roundingPolicy;

    @Column(name = "components_json", nullable = false, updatable = false)
    private String componentsJson;

    @Column(name = "usage_json", nullable = false, updatable = false)
    private String usageJson;

    @Column(name = "bill_json", nullable = false, updatable = false)
    private String billJson;

    @Column(name = "total_lkr", nullable = false, updatable = false)
    private BigDecimal totalLkr;

    @Column(name = "outcome", nullable = false, updatable = false)
    private String outcome;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    protected TariffQuoteSnapshotEntity() {}

    public TariffQuoteSnapshotEntity(
            String id,
            String organizationId,
            String siteId,
            String stationId,
            Integer evseId,
            String tariffVersionId,
            Instant quotedAt,
            String timezone,
            String currency,
            String roundingPolicy,
            String componentsJson,
            String usageJson,
            String billJson,
            BigDecimal totalLkr,
            String outcome
    ) {
        this.id = id;
        this.organizationId = organizationId;
        this.siteId = siteId;
        this.stationId = stationId;
        this.evseId = evseId;
        this.tariffVersionId = tariffVersionId;
        this.quotedAt = quotedAt;
        this.timezone = timezone;
        this.currency = currency;
        this.roundingPolicy = roundingPolicy;
        this.componentsJson = componentsJson;
        this.usageJson = usageJson;
        this.billJson = billJson;
        this.totalLkr = totalLkr;
        this.outcome = outcome;
        this.createdAt = Instant.now();
    }

    public String getId() { return id; }
    public String getOrganizationId() { return organizationId; }
    public String getSiteId() { return siteId; }
    public String getStationId() { return stationId; }
    public Integer getEvseId() { return evseId; }
    public String getTariffVersionId() { return tariffVersionId; }
    public Instant getQuotedAt() { return quotedAt; }
    public String getTimezone() { return timezone; }
    public String getCurrency() { return currency; }
    public String getRoundingPolicy() { return roundingPolicy; }
    public String getComponentsJson() { return componentsJson; }
    public String getUsageJson() { return usageJson; }
    public String getBillJson() { return billJson; }
    public BigDecimal getTotalLkr() { return totalLkr; }
    public String getOutcome() { return outcome; }
    public Instant getCreatedAt() { return createdAt; }
}
