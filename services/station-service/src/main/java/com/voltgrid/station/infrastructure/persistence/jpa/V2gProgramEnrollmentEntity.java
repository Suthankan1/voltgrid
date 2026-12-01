package com.voltgrid.station.infrastructure.persistence.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.Objects;

@Entity
@Table(name = "v2g_program_enrollments")
public class V2gProgramEnrollmentEntity {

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

    @Column(name = "utility_program_id", nullable = false, length = 128)
    private String utilityProgramId;

    @Column(name = "vehicle_compatible", nullable = false)
    private boolean vehicleCompatible;

    @Column(name = "evse_compatible", nullable = false)
    private boolean evseCompatible;

    @Column(name = "protocol_supports_bidirectional", nullable = false)
    private boolean protocolSupportsBidirectional;

    @Column(name = "driver_opt_in", nullable = false)
    private boolean driverOptIn;

    @Column(name = "export_limit_watts", nullable = false)
    private int exportLimitWatts;

    @Column(name = "planned_export_watts", nullable = false)
    private int plannedExportWatts;

    @Column(name = "status", nullable = false, length = 32)
    private String status;

    @Column(name = "grid_export_authorized", nullable = false)
    private boolean gridExportAuthorized;

    @Column(name = "rationale", nullable = false)
    private String rationale;

    @Column(name = "version", nullable = false)
    private int version;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected V2gProgramEnrollmentEntity() {
    }

    public V2gProgramEnrollmentEntity(
            String id,
            String organizationId,
            String siteId,
            String stationId,
            int evseId,
            String vehicleId,
            String utilityProgramId,
            boolean vehicleCompatible,
            boolean evseCompatible,
            boolean protocolSupportsBidirectional,
            boolean driverOptIn,
            int exportLimitWatts,
            int plannedExportWatts,
            String status,
            boolean gridExportAuthorized,
            String rationale,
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
        this.utilityProgramId = Objects.requireNonNull(utilityProgramId, "utilityProgramId");
        this.vehicleCompatible = vehicleCompatible;
        this.evseCompatible = evseCompatible;
        this.protocolSupportsBidirectional = protocolSupportsBidirectional;
        this.driverOptIn = driverOptIn;
        this.exportLimitWatts = exportLimitWatts;
        this.plannedExportWatts = plannedExportWatts;
        this.status = Objects.requireNonNull(status, "status");
        this.gridExportAuthorized = gridExportAuthorized;
        this.rationale = Objects.requireNonNull(rationale, "rationale");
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

    public String getUtilityProgramId() {
        return utilityProgramId;
    }

    public boolean isVehicleCompatible() {
        return vehicleCompatible;
    }

    public boolean isEvseCompatible() {
        return evseCompatible;
    }

    public boolean isProtocolSupportsBidirectional() {
        return protocolSupportsBidirectional;
    }

    public boolean isDriverOptIn() {
        return driverOptIn;
    }

    public int getExportLimitWatts() {
        return exportLimitWatts;
    }

    public int getPlannedExportWatts() {
        return plannedExportWatts;
    }

    public String getStatus() {
        return status;
    }

    public boolean isGridExportAuthorized() {
        return gridExportAuthorized;
    }

    public String getRationale() {
        return rationale;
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
            String utilityProgramId,
            boolean vehicleCompatible,
            boolean evseCompatible,
            boolean protocolSupportsBidirectional,
            boolean driverOptIn,
            int exportLimitWatts,
            int plannedExportWatts,
            String status,
            boolean gridExportAuthorized,
            String rationale,
            int version,
            Instant updatedAt
    ) {
        this.stationId = Objects.requireNonNull(stationId, "stationId");
        this.evseId = evseId;
        this.vehicleId = vehicleId;
        this.utilityProgramId = Objects.requireNonNull(utilityProgramId, "utilityProgramId");
        this.vehicleCompatible = vehicleCompatible;
        this.evseCompatible = evseCompatible;
        this.protocolSupportsBidirectional = protocolSupportsBidirectional;
        this.driverOptIn = driverOptIn;
        this.exportLimitWatts = exportLimitWatts;
        this.plannedExportWatts = plannedExportWatts;
        this.status = Objects.requireNonNull(status, "status");
        this.gridExportAuthorized = gridExportAuthorized;
        this.rationale = Objects.requireNonNull(rationale, "rationale");
        this.version = version;
        this.updatedAt = Objects.requireNonNull(updatedAt, "updatedAt");
    }
}
