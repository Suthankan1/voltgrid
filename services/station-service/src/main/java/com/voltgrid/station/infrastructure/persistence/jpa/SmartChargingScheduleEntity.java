package com.voltgrid.station.infrastructure.persistence.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.Objects;

@Entity
@Table(name = "smart_charging_schedules")
public class SmartChargingScheduleEntity {

    @Id
    @Column(name = "id", nullable = false, length = 64)
    private String id;

    @Column(name = "organization_id", nullable = false, length = 64)
    private String organizationId;

    @Column(name = "site_id", nullable = false, length = 64)
    private String siteId;

    @Column(name = "station_id", nullable = false, length = 255)
    private String stationId;

    @Column(name = "evse_id", nullable = false)
    private int evseId;

    @Column(name = "vehicle_id", length = 64)
    private String vehicleId;

    @Column(name = "departure_at", nullable = false)
    private Instant departureAt;

    @Column(name = "energy_need_wh", nullable = false)
    private long energyNeedWh;

    @Column(name = "site_limit_amps", nullable = false)
    private int siteLimitAmps;

    @Column(name = "planned_amps", nullable = false)
    private int plannedAmps;

    @Column(name = "status", nullable = false, length = 32)
    private String status;

    @Column(name = "feasibility_note", nullable = false)
    private String feasibilityNote;

    @Column(name = "readiness_guaranteed", nullable = false)
    private boolean readinessGuaranteed;

    @Column(name = "version", nullable = false)
    private int version;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected SmartChargingScheduleEntity() {
    }

    public SmartChargingScheduleEntity(
            String id,
            String organizationId,
            String siteId,
            String stationId,
            int evseId,
            String vehicleId,
            Instant departureAt,
            long energyNeedWh,
            int siteLimitAmps,
            int plannedAmps,
            String status,
            String feasibilityNote,
            boolean readinessGuaranteed,
            int version,
            Instant createdAt,
            Instant updatedAt
    ) {
        this.id = Objects.requireNonNull(id, "id");
        this.organizationId = Objects.requireNonNull(organizationId, "organizationId");
        this.siteId = Objects.requireNonNull(siteId, "siteId");
        this.stationId = Objects.requireNonNull(stationId, "stationId");
        this.evseId = evseId;
        this.vehicleId = vehicleId;
        this.departureAt = Objects.requireNonNull(departureAt, "departureAt");
        this.energyNeedWh = energyNeedWh;
        this.siteLimitAmps = siteLimitAmps;
        this.plannedAmps = plannedAmps;
        this.status = Objects.requireNonNull(status, "status");
        this.feasibilityNote = Objects.requireNonNull(feasibilityNote, "feasibilityNote");
        this.readinessGuaranteed = readinessGuaranteed;
        this.version = version;
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt");
        this.updatedAt = Objects.requireNonNull(updatedAt, "updatedAt");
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

    public String getStationId() {
        return stationId;
    }

    public int getEvseId() {
        return evseId;
    }

    public String getVehicleId() {
        return vehicleId;
    }

    public Instant getDepartureAt() {
        return departureAt;
    }

    public long getEnergyNeedWh() {
        return energyNeedWh;
    }

    public int getSiteLimitAmps() {
        return siteLimitAmps;
    }

    public int getPlannedAmps() {
        return plannedAmps;
    }

    public String getStatus() {
        return status;
    }

    public String getFeasibilityNote() {
        return feasibilityNote;
    }

    public boolean isReadinessGuaranteed() {
        return readinessGuaranteed;
    }

    public int getVersion() {
        return version;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void replaceMutableState(
            String stationId,
            int evseId,
            String vehicleId,
            Instant departureAt,
            long energyNeedWh,
            int siteLimitAmps,
            int plannedAmps,
            String status,
            String feasibilityNote,
            boolean readinessGuaranteed,
            int version,
            Instant updatedAt
    ) {
        this.stationId = Objects.requireNonNull(stationId, "stationId");
        this.evseId = evseId;
        this.vehicleId = vehicleId;
        this.departureAt = Objects.requireNonNull(departureAt, "departureAt");
        this.energyNeedWh = energyNeedWh;
        this.siteLimitAmps = siteLimitAmps;
        this.plannedAmps = plannedAmps;
        this.status = Objects.requireNonNull(status, "status");
        this.feasibilityNote = Objects.requireNonNull(feasibilityNote, "feasibilityNote");
        this.readinessGuaranteed = readinessGuaranteed;
        this.version = version;
        this.updatedAt = Objects.requireNonNull(updatedAt, "updatedAt");
    }
}
