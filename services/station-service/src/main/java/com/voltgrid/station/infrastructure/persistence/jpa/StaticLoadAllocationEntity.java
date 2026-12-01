package com.voltgrid.station.infrastructure.persistence.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.Objects;

@Entity
@Table(name = "site_static_load_allocations")
public class StaticLoadAllocationEntity {

    @Id
    @Column(name = "id", nullable = false, length = 64)
    private String id;

    @Column(name = "organization_id", nullable = false, length = 64)
    private String organizationId;

    @Column(name = "site_id", nullable = false, length = 64)
    private String siteId;

    @Column(name = "import_limit_id", nullable = false, length = 64)
    private String importLimitId;

    @Column(name = "station_id", nullable = false)
    private String stationId;

    @Column(name = "evse_id", nullable = false)
    private int evseId;

    @Column(name = "allocated_amps", nullable = false)
    private int allocatedAmps;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected StaticLoadAllocationEntity() {
    }

    public StaticLoadAllocationEntity(
            String id,
            String organizationId,
            String siteId,
            String importLimitId,
            String stationId,
            int evseId,
            int allocatedAmps,
            Instant createdAt
    ) {
        this.id = Objects.requireNonNull(id, "id");
        this.organizationId = Objects.requireNonNull(organizationId, "organizationId");
        this.siteId = Objects.requireNonNull(siteId, "siteId");
        this.importLimitId = Objects.requireNonNull(importLimitId, "importLimitId");
        this.stationId = Objects.requireNonNull(stationId, "stationId");
        this.evseId = evseId;
        this.allocatedAmps = allocatedAmps;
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

    public String getImportLimitId() {
        return importLimitId;
    }

    public String getStationId() {
        return stationId;
    }

    public int getEvseId() {
        return evseId;
    }

    public int getAllocatedAmps() {
        return allocatedAmps;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void replaceMutableState(int allocatedAmps) {
        this.allocatedAmps = allocatedAmps;
    }
}
