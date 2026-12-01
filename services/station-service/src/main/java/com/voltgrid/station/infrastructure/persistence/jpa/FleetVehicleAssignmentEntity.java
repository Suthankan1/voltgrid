package com.voltgrid.station.infrastructure.persistence.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.Objects;

@Entity
@Table(name = "fleet_vehicle_assignments")
public class FleetVehicleAssignmentEntity {

    @Id
    @Column(name = "id", nullable = false, length = 64)
    private String id;

    @Column(name = "organization_id", nullable = false, length = 64)
    private String organizationId;

    @Column(name = "fleet_id", nullable = false, length = 64)
    private String fleetId;

    @Column(name = "vehicle_id", nullable = false, length = 64)
    private String vehicleId;

    @Column(name = "driver_subject_id", length = 255)
    private String driverSubjectId;

    @Column(name = "depot_id", length = 64)
    private String depotId;

    @Column(name = "effective_from", nullable = false)
    private Instant effectiveFrom;

    @Column(name = "effective_to")
    private Instant effectiveTo;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected FleetVehicleAssignmentEntity() {
    }

    public FleetVehicleAssignmentEntity(
            String id,
            String organizationId,
            String fleetId,
            String vehicleId,
            String driverSubjectId,
            String depotId,
            Instant effectiveFrom,
            Instant effectiveTo,
            Instant createdAt
    ) {
        this.id = Objects.requireNonNull(id, "id");
        this.organizationId = Objects.requireNonNull(organizationId, "organizationId");
        this.fleetId = Objects.requireNonNull(fleetId, "fleetId");
        this.vehicleId = Objects.requireNonNull(vehicleId, "vehicleId");
        this.driverSubjectId = driverSubjectId;
        this.depotId = depotId;
        this.effectiveFrom = Objects.requireNonNull(effectiveFrom, "effectiveFrom");
        this.effectiveTo = effectiveTo;
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt");
    }

    public String getId() {
        return id;
    }

    public String getOrganizationId() {
        return organizationId;
    }

    public String getFleetId() {
        return fleetId;
    }

    public String getVehicleId() {
        return vehicleId;
    }

    public String getDriverSubjectId() {
        return driverSubjectId;
    }

    public String getDepotId() {
        return depotId;
    }

    public Instant getEffectiveFrom() {
        return effectiveFrom;
    }

    public Instant getEffectiveTo() {
        return effectiveTo;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void replaceMutableState(
            String driverSubjectId,
            String depotId,
            Instant effectiveFrom,
            Instant effectiveTo
    ) {
        this.driverSubjectId = driverSubjectId;
        this.depotId = depotId;
        this.effectiveFrom = Objects.requireNonNull(effectiveFrom, "effectiveFrom");
        this.effectiveTo = effectiveTo;
    }
}
