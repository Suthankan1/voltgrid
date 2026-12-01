package com.voltgrid.station.domain.vehicle;

import com.voltgrid.station.domain.evse.ConnectorPowerType;

import java.time.Instant;
import java.util.Objects;

public record DriverVehicle(
        String id,
        String organizationId,
        String driverSubjectId,
        String displayName,
        String connectorStandard,
        ConnectorPowerType powerType,
        String catalogueEntryId,
        VehicleAttributeSource attributeSource,
        boolean isDefault,
        DriverVehicleStatus status,
        Instant createdAt,
        Instant updatedAt,
        Instant deletedAt
) {
    public DriverVehicle {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(organizationId, "organizationId");
        Objects.requireNonNull(driverSubjectId, "driverSubjectId");
        Objects.requireNonNull(displayName, "displayName");
        Objects.requireNonNull(attributeSource, "attributeSource");
        Objects.requireNonNull(status, "status");
        Objects.requireNonNull(createdAt, "createdAt");
        Objects.requireNonNull(updatedAt, "updatedAt");
        if (attributeSource == VehicleAttributeSource.CATALOGUE_REF && catalogueEntryId == null) {
            throw new IllegalArgumentException("catalogueEntryId required for CATALOGUE_REF");
        }
        if (attributeSource == VehicleAttributeSource.USER_DECLARED && catalogueEntryId != null) {
            throw new IllegalArgumentException("catalogueEntryId must be null for USER_DECLARED");
        }
        if (status == DriverVehicleStatus.DELETED && deletedAt == null) {
            throw new IllegalArgumentException("deletedAt required when DELETED");
        }
        if (status == DriverVehicleStatus.ACTIVE && deletedAt != null) {
            throw new IllegalArgumentException("deletedAt must be null when ACTIVE");
        }
    }

    public boolean isActive() {
        return status == DriverVehicleStatus.ACTIVE;
    }
}
