package com.voltgrid.station.infrastructure.persistence.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "tariff_versions")
public class TariffVersionEntity {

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

    @Column(name = "scope", nullable = false, updatable = false)
    private String scope;

    @Column(name = "version", nullable = false, updatable = false)
    private int version;

    @Column(name = "currency", nullable = false, updatable = false)
    private String currency;

    @Column(name = "timezone", nullable = false, updatable = false)
    private String timezone;

    @Column(name = "rounding_policy", nullable = false, updatable = false)
    private String roundingPolicy;

    @Column(name = "effective_from", nullable = false, updatable = false)
    private Instant effectiveFrom;

    @Column(name = "effective_to")
    private Instant effectiveTo;

    @Column(name = "status", nullable = false)
    private String status;

    @Column(name = "components_json", nullable = false, updatable = false)
    private String componentsJson;

    @Column(name = "created_by", nullable = false, updatable = false)
    private String createdBy;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    protected TariffVersionEntity() {}

    public TariffVersionEntity(
            String id,
            String organizationId,
            String siteId,
            String stationId,
            Integer evseId,
            String scope,
            int version,
            String currency,
            String timezone,
            String roundingPolicy,
            Instant effectiveFrom,
            Instant effectiveTo,
            String status,
            String componentsJson,
            String createdBy
    ) {
        this.id = id;
        this.organizationId = organizationId;
        this.siteId = siteId;
        this.stationId = stationId;
        this.evseId = evseId;
        this.scope = scope;
        this.version = version;
        this.currency = currency;
        this.timezone = timezone;
        this.roundingPolicy = roundingPolicy;
        this.effectiveFrom = effectiveFrom;
        this.effectiveTo = effectiveTo;
        this.status = status;
        this.componentsJson = componentsJson;
        this.createdBy = createdBy;
        this.createdAt = Instant.now();
    }

    public String getId() { return id; }
    public String getOrganizationId() { return organizationId; }
    public String getSiteId() { return siteId; }
    public String getStationId() { return stationId; }
    public Integer getEvseId() { return evseId; }
    public String getScope() { return scope; }
    public int getVersion() { return version; }
    public String getCurrency() { return currency; }
    public String getTimezone() { return timezone; }
    public String getRoundingPolicy() { return roundingPolicy; }
    public Instant getEffectiveFrom() { return effectiveFrom; }
    public Instant getEffectiveTo() { return effectiveTo; }
    public String getStatus() { return status; }
    public String getComponentsJson() { return componentsJson; }
    public String getCreatedBy() { return createdBy; }
    public Instant getCreatedAt() { return createdAt; }

    public void supersede(Instant closedAt) {
        this.status = "SUPERSEDED";
        this.effectiveTo = closedAt;
    }
}
