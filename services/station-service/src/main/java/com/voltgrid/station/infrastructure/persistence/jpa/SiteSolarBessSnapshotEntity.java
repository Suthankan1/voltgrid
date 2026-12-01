package com.voltgrid.station.infrastructure.persistence.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.Objects;

@Entity
@Table(name = "site_solar_bess_snapshots")
public class SiteSolarBessSnapshotEntity {

    @Id
    @Column(name = "id", nullable = false, length = 64)
    private String id;

    @Column(name = "organization_id", nullable = false, length = 64)
    private String organizationId;

    @Column(name = "site_id", nullable = false, length = 64)
    private String siteId;

    @Column(name = "observed_at", nullable = false)
    private Instant observedAt;

    @Column(name = "meter_import_watts")
    private Long meterImportWatts;

    @Column(name = "pv_generation_watts")
    private Long pvGenerationWatts;

    @Column(name = "battery_power_watts")
    private Long batteryPowerWatts;

    @Column(name = "battery_soc_percent")
    private Integer batterySocPercent;

    @Column(name = "battery_min_soc_percent", nullable = false)
    private int batteryMinSocPercent;

    @Column(name = "battery_max_soc_percent", nullable = false)
    private int batteryMaxSocPercent;

    @Column(name = "inverter_max_charge_watts")
    private Integer inverterMaxChargeWatts;

    @Column(name = "inverter_max_discharge_watts")
    private Integer inverterMaxDischargeWatts;

    @Column(name = "grid_import_cap_watts")
    private Integer gridImportCapWatts;

    @Column(name = "meter_freshness", nullable = false, length = 16)
    private String meterFreshness;

    @Column(name = "pv_freshness", nullable = false, length = 16)
    private String pvFreshness;

    @Column(name = "battery_freshness", nullable = false, length = 16)
    private String batteryFreshness;

    @Column(name = "safe_fallback_active", nullable = false)
    private boolean safeFallbackActive;

    @Column(name = "note", nullable = false)
    private String note;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected SiteSolarBessSnapshotEntity() {
    }

    public SiteSolarBessSnapshotEntity(
            String id,
            String organizationId,
            String siteId,
            Instant observedAt,
            Long meterImportWatts,
            Long pvGenerationWatts,
            Long batteryPowerWatts,
            Integer batterySocPercent,
            int batteryMinSocPercent,
            int batteryMaxSocPercent,
            Integer inverterMaxChargeWatts,
            Integer inverterMaxDischargeWatts,
            Integer gridImportCapWatts,
            String meterFreshness,
            String pvFreshness,
            String batteryFreshness,
            boolean safeFallbackActive,
            String note,
            Instant createdAt
    ) {
        this.id = Objects.requireNonNull(id, "id");
        this.organizationId = Objects.requireNonNull(organizationId, "organizationId");
        this.siteId = Objects.requireNonNull(siteId, "siteId");
        this.observedAt = Objects.requireNonNull(observedAt, "observedAt");
        this.meterImportWatts = meterImportWatts;
        this.pvGenerationWatts = pvGenerationWatts;
        this.batteryPowerWatts = batteryPowerWatts;
        this.batterySocPercent = batterySocPercent;
        this.batteryMinSocPercent = batteryMinSocPercent;
        this.batteryMaxSocPercent = batteryMaxSocPercent;
        this.inverterMaxChargeWatts = inverterMaxChargeWatts;
        this.inverterMaxDischargeWatts = inverterMaxDischargeWatts;
        this.gridImportCapWatts = gridImportCapWatts;
        this.meterFreshness = Objects.requireNonNull(meterFreshness, "meterFreshness");
        this.pvFreshness = Objects.requireNonNull(pvFreshness, "pvFreshness");
        this.batteryFreshness = Objects.requireNonNull(batteryFreshness, "batteryFreshness");
        this.safeFallbackActive = safeFallbackActive;
        this.note = Objects.requireNonNull(note, "note");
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

    public Instant getObservedAt() {
        return observedAt;
    }

    public Long getMeterImportWatts() {
        return meterImportWatts;
    }

    public Long getPvGenerationWatts() {
        return pvGenerationWatts;
    }

    public Long getBatteryPowerWatts() {
        return batteryPowerWatts;
    }

    public Integer getBatterySocPercent() {
        return batterySocPercent;
    }

    public int getBatteryMinSocPercent() {
        return batteryMinSocPercent;
    }

    public int getBatteryMaxSocPercent() {
        return batteryMaxSocPercent;
    }

    public Integer getInverterMaxChargeWatts() {
        return inverterMaxChargeWatts;
    }

    public Integer getInverterMaxDischargeWatts() {
        return inverterMaxDischargeWatts;
    }

    public Integer getGridImportCapWatts() {
        return gridImportCapWatts;
    }

    public String getMeterFreshness() {
        return meterFreshness;
    }

    public String getPvFreshness() {
        return pvFreshness;
    }

    public String getBatteryFreshness() {
        return batteryFreshness;
    }

    public boolean isSafeFallbackActive() {
        return safeFallbackActive;
    }

    public String getNote() {
        return note;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
