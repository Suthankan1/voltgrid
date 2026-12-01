package com.voltgrid.station.infrastructure.persistence.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.Objects;

@Entity
@Table(name = "micromobility_vehicle_profiles")
public class MicromobilityVehicleProfileEntity {

    @Id
    @Column(name = "id", nullable = false, length = 64)
    private String id;

    @Column(name = "organization_id", nullable = false, length = 64)
    private String organizationId;

    @Column(name = "driver_subject_id", nullable = false)
    private String driverSubjectId;

    @Column(name = "vehicle_class", nullable = false, length = 32)
    private String vehicleClass;

    @Column(name = "connector_type", nullable = false, length = 64)
    private String connectorType;

    @Column(name = "battery_capacity_wh")
    private Long batteryCapacityWh;

    @Column(name = "max_charge_amps")
    private Integer maxChargeAmps;

    @Column(name = "status", nullable = false, length = 32)
    private String status;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected MicromobilityVehicleProfileEntity() {
    }

    public MicromobilityVehicleProfileEntity(
            String id,
            String organizationId,
            String driverSubjectId,
            String vehicleClass,
            String connectorType,
            Long batteryCapacityWh,
            Integer maxChargeAmps,
            String status,
            Instant createdAt,
            Instant updatedAt
    ) {
        this.id = Objects.requireNonNull(id, "id");
        this.organizationId = Objects.requireNonNull(organizationId, "organizationId");
        this.driverSubjectId = Objects.requireNonNull(driverSubjectId, "driverSubjectId");
        this.vehicleClass = Objects.requireNonNull(vehicleClass, "vehicleClass");
        this.connectorType = Objects.requireNonNull(connectorType, "connectorType");
        this.batteryCapacityWh = batteryCapacityWh;
        this.maxChargeAmps = maxChargeAmps;
        this.status = Objects.requireNonNull(status, "status");
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt");
        this.updatedAt = Objects.requireNonNull(updatedAt, "updatedAt");
    }

    public String getId() {
        return id;
    }

    public String getOrganizationId() {
        return organizationId;
    }

    public String getDriverSubjectId() {
        return driverSubjectId;
    }

    public String getVehicleClass() {
        return vehicleClass;
    }

    public String getConnectorType() {
        return connectorType;
    }

    public Long getBatteryCapacityWh() {
        return batteryCapacityWh;
    }

    public Integer getMaxChargeAmps() {
        return maxChargeAmps;
    }

    public String getStatus() {
        return status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void replaceMutableState(
            String driverSubjectId,
            String vehicleClass,
            String connectorType,
            Long batteryCapacityWh,
            Integer maxChargeAmps,
            String status,
            Instant updatedAt
    ) {
        this.driverSubjectId = Objects.requireNonNull(driverSubjectId, "driverSubjectId");
        this.vehicleClass = Objects.requireNonNull(vehicleClass, "vehicleClass");
        this.connectorType = Objects.requireNonNull(connectorType, "connectorType");
        this.batteryCapacityWh = batteryCapacityWh;
        this.maxChargeAmps = maxChargeAmps;
        this.status = Objects.requireNonNull(status, "status");
        this.updatedAt = Objects.requireNonNull(updatedAt, "updatedAt");
    }
}
