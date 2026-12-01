package com.voltgrid.station.infrastructure.persistence.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.Objects;

@Entity
@Table(name = "driver_vehicles")
public class DriverVehicleEntity {

    @Id
    @Column(name = "id", nullable = false, length = 64)
    private String id;

    @Column(name = "organization_id", nullable = false, length = 64)
    private String organizationId;

    @Column(name = "driver_subject_id", nullable = false, length = 255)
    private String driverSubjectId;

    @Column(name = "display_name", nullable = false, length = 128)
    private String displayName;

    @Column(name = "connector_standard", length = 64)
    private String connectorStandard;

    @Column(name = "power_type", length = 8)
    private String powerType;

    @Column(name = "catalogue_entry_id", length = 64)
    private String catalogueEntryId;

    @Column(name = "attribute_source", nullable = false, length = 32)
    private String attributeSource;

    @Column(name = "is_default", nullable = false)
    private boolean defaultVehicle;

    @Column(name = "status", nullable = false, length = 32)
    private String status;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Column(name = "deleted_at")
    private Instant deletedAt;

    protected DriverVehicleEntity() {
    }

    public DriverVehicleEntity(
            String id,
            String organizationId,
            String driverSubjectId,
            String displayName,
            String connectorStandard,
            String powerType,
            String catalogueEntryId,
            String attributeSource,
            boolean defaultVehicle,
            String status,
            Instant createdAt,
            Instant updatedAt,
            Instant deletedAt
    ) {
        this.id = Objects.requireNonNull(id, "id");
        this.organizationId = Objects.requireNonNull(organizationId, "organizationId");
        this.driverSubjectId = Objects.requireNonNull(driverSubjectId, "driverSubjectId");
        this.displayName = Objects.requireNonNull(displayName, "displayName");
        this.connectorStandard = connectorStandard;
        this.powerType = powerType;
        this.catalogueEntryId = catalogueEntryId;
        this.attributeSource = Objects.requireNonNull(attributeSource, "attributeSource");
        this.defaultVehicle = defaultVehicle;
        this.status = Objects.requireNonNull(status, "status");
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt");
        this.updatedAt = Objects.requireNonNull(updatedAt, "updatedAt");
        this.deletedAt = deletedAt;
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

    public String getDisplayName() {
        return displayName;
    }

    public String getConnectorStandard() {
        return connectorStandard;
    }

    public String getPowerType() {
        return powerType;
    }

    public String getCatalogueEntryId() {
        return catalogueEntryId;
    }

    public String getAttributeSource() {
        return attributeSource;
    }

    public boolean isDefaultVehicle() {
        return defaultVehicle;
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

    public Instant getDeletedAt() {
        return deletedAt;
    }

    public void replaceMutableState(
            String displayName,
            String connectorStandard,
            String powerType,
            String catalogueEntryId,
            String attributeSource,
            boolean defaultVehicle,
            String status,
            Instant updatedAt,
            Instant deletedAt
    ) {
        this.displayName = Objects.requireNonNull(displayName, "displayName");
        this.connectorStandard = connectorStandard;
        this.powerType = powerType;
        this.catalogueEntryId = catalogueEntryId;
        this.attributeSource = Objects.requireNonNull(attributeSource, "attributeSource");
        this.defaultVehicle = defaultVehicle;
        this.status = Objects.requireNonNull(status, "status");
        this.updatedAt = Objects.requireNonNull(updatedAt, "updatedAt");
        this.deletedAt = deletedAt;
    }
}
