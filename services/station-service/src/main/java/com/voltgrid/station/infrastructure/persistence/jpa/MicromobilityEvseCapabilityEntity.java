package com.voltgrid.station.infrastructure.persistence.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.Objects;

@Entity
@Table(name = "micromobility_evse_capabilities")
public class MicromobilityEvseCapabilityEntity {

    @Id
    @Column(name = "id", nullable = false, length = 64)
    private String id;

    @Column(name = "organization_id", nullable = false, length = 64)
    private String organizationId;

    @Column(name = "station_id", nullable = false)
    private String stationId;

    @Column(name = "evse_id", nullable = false)
    private int evseId;

    @Column(name = "supported_vehicle_class", nullable = false, length = 32)
    private String supportedVehicleClass;

    @Column(name = "connector_type", nullable = false, length = 64)
    private String connectorType;

    @Column(name = "supports_charging", nullable = false)
    private boolean supportsCharging;

    @Column(name = "supports_battery_swap", nullable = false)
    private boolean supportsBatterySwap;

    @Column(name = "capability_source", nullable = false)
    private String capabilitySource;

    @Column(name = "verified_at")
    private Instant verifiedAt;

    @Column(name = "status", nullable = false, length = 32)
    private String status;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected MicromobilityEvseCapabilityEntity() {
    }

    public MicromobilityEvseCapabilityEntity(
            String id,
            String organizationId,
            String stationId,
            int evseId,
            String supportedVehicleClass,
            String connectorType,
            boolean supportsCharging,
            boolean supportsBatterySwap,
            String capabilitySource,
            Instant verifiedAt,
            String status,
            Instant createdAt
    ) {
        this.id = Objects.requireNonNull(id, "id");
        this.organizationId = Objects.requireNonNull(organizationId, "organizationId");
        this.stationId = Objects.requireNonNull(stationId, "stationId");
        this.evseId = evseId;
        this.supportedVehicleClass = Objects.requireNonNull(supportedVehicleClass, "supportedVehicleClass");
        this.connectorType = Objects.requireNonNull(connectorType, "connectorType");
        this.supportsCharging = supportsCharging;
        this.supportsBatterySwap = supportsBatterySwap;
        this.capabilitySource = Objects.requireNonNull(capabilitySource, "capabilitySource");
        this.verifiedAt = verifiedAt;
        this.status = Objects.requireNonNull(status, "status");
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt");
    }

    public String getId() {
        return id;
    }

    public String getOrganizationId() {
        return organizationId;
    }

    public String getStationId() {
        return stationId;
    }

    public int getEvseId() {
        return evseId;
    }

    public String getSupportedVehicleClass() {
        return supportedVehicleClass;
    }

    public String getConnectorType() {
        return connectorType;
    }

    public boolean isSupportsCharging() {
        return supportsCharging;
    }

    public boolean isSupportsBatterySwap() {
        return supportsBatterySwap;
    }

    public String getCapabilitySource() {
        return capabilitySource;
    }

    public Instant getVerifiedAt() {
        return verifiedAt;
    }

    public String getStatus() {
        return status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void replaceMutableState(
            boolean supportsCharging,
            boolean supportsBatterySwap,
            String capabilitySource,
            Instant verifiedAt,
            String status
    ) {
        this.supportsCharging = supportsCharging;
        this.supportsBatterySwap = supportsBatterySwap;
        this.capabilitySource = Objects.requireNonNull(capabilitySource, "capabilitySource");
        this.verifiedAt = verifiedAt;
        this.status = Objects.requireNonNull(status, "status");
    }
}
