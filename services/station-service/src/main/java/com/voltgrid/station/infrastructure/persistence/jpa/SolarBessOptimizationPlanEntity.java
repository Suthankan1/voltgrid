package com.voltgrid.station.infrastructure.persistence.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.Objects;

@Entity
@Table(name = "solar_bess_optimization_plans")
public class SolarBessOptimizationPlanEntity {

    @Id
    @Column(name = "id", nullable = false, length = 64)
    private String id;

    @Column(name = "organization_id", nullable = false, length = 64)
    private String organizationId;

    @Column(name = "site_id", nullable = false, length = 64)
    private String siteId;

    @Column(name = "snapshot_id", nullable = false, length = 64)
    private String snapshotId;

    @Column(name = "status", nullable = false, length = 32)
    private String status;

    @Column(name = "target_battery_power_watts", nullable = false)
    private int targetBatteryPowerWatts;

    @Column(name = "expected_grid_import_watts", nullable = false)
    private int expectedGridImportWatts;

    @Column(name = "respects_battery_bounds", nullable = false)
    private boolean respectsBatteryBounds;

    @Column(name = "respects_inverter_limits", nullable = false)
    private boolean respectsInverterLimits;

    @Column(name = "respects_grid_import_cap", nullable = false)
    private boolean respectsGridImportCap;

    @Column(name = "live_dispatch_authorized", nullable = false)
    private boolean liveDispatchAuthorized;

    @Column(name = "rationale", nullable = false)
    private String rationale;

    @Column(name = "version", nullable = false)
    private int version;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected SolarBessOptimizationPlanEntity() {
    }

    public SolarBessOptimizationPlanEntity(
            String id,
            String organizationId,
            String siteId,
            String snapshotId,
            String status,
            int targetBatteryPowerWatts,
            int expectedGridImportWatts,
            boolean respectsBatteryBounds,
            boolean respectsInverterLimits,
            boolean respectsGridImportCap,
            boolean liveDispatchAuthorized,
            String rationale,
            int version,
            Instant createdAt,
            Instant updatedAt
    ) {
        this.id = Objects.requireNonNull(id, "id");
        this.organizationId = Objects.requireNonNull(organizationId, "organizationId");
        this.siteId = Objects.requireNonNull(siteId, "siteId");
        this.snapshotId = Objects.requireNonNull(snapshotId, "snapshotId");
        this.status = Objects.requireNonNull(status, "status");
        this.targetBatteryPowerWatts = targetBatteryPowerWatts;
        this.expectedGridImportWatts = expectedGridImportWatts;
        this.respectsBatteryBounds = respectsBatteryBounds;
        this.respectsInverterLimits = respectsInverterLimits;
        this.respectsGridImportCap = respectsGridImportCap;
        this.liveDispatchAuthorized = liveDispatchAuthorized;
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

    public String getSnapshotId() {
        return snapshotId;
    }

    public String getStatus() {
        return status;
    }

    public int getTargetBatteryPowerWatts() {
        return targetBatteryPowerWatts;
    }

    public int getExpectedGridImportWatts() {
        return expectedGridImportWatts;
    }

    public boolean isRespectsBatteryBounds() {
        return respectsBatteryBounds;
    }

    public boolean isRespectsInverterLimits() {
        return respectsInverterLimits;
    }

    public boolean isRespectsGridImportCap() {
        return respectsGridImportCap;
    }

    public boolean isLiveDispatchAuthorized() {
        return liveDispatchAuthorized;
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
            String status,
            int targetBatteryPowerWatts,
            int expectedGridImportWatts,
            boolean respectsBatteryBounds,
            boolean respectsInverterLimits,
            boolean respectsGridImportCap,
            boolean liveDispatchAuthorized,
            String rationale,
            int version,
            Instant updatedAt
    ) {
        this.status = Objects.requireNonNull(status, "status");
        this.targetBatteryPowerWatts = targetBatteryPowerWatts;
        this.expectedGridImportWatts = expectedGridImportWatts;
        this.respectsBatteryBounds = respectsBatteryBounds;
        this.respectsInverterLimits = respectsInverterLimits;
        this.respectsGridImportCap = respectsGridImportCap;
        this.liveDispatchAuthorized = liveDispatchAuthorized;
        this.rationale = Objects.requireNonNull(rationale, "rationale");
        this.version = version;
        this.updatedAt = Objects.requireNonNull(updatedAt, "updatedAt");
    }
}
