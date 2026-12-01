package com.voltgrid.station.application.vehicle;

import com.voltgrid.station.domain.evse.ConnectorPowerType;
import com.voltgrid.station.domain.vehicle.DriverVehicle;
import com.voltgrid.station.domain.vehicle.DriverVehicleStatus;
import com.voltgrid.station.domain.vehicle.VehicleAttributeSource;
import com.voltgrid.station.domain.vehicle.VehicleCatalogueMode;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * DRV-03 driver vehicle CRUD foundation. Soft-delete preserves historical session ownership.
 * Verified catalogue promotion stays gated ({@link VehicleCatalogueMode#UNVERIFIED_ONLY}).
 */
@Service
public class DriverVehicleService {

    public static final VehicleCatalogueMode CATALOGUE_MODE = VehicleCatalogueMode.UNVERIFIED_ONLY;

    private final DriverVehicleStore store;
    private final Clock clock;

    public DriverVehicleService(DriverVehicleStore store, Clock clock) {
        this.store = store;
        this.clock = clock;
    }

    public VehicleCatalogueMode catalogueMode() {
        return CATALOGUE_MODE;
    }

    public DriverVehicle createUserDeclared(
            String organizationId,
            String driverSubjectId,
            String displayName,
            String connectorStandard,
            ConnectorPowerType powerType,
            boolean makeDefault
    ) {
        requireNonBlank(organizationId, "organizationId");
        requireNonBlank(driverSubjectId, "driverSubjectId");
        requireNonBlank(displayName, "displayName");

        Instant now = clock.instant();
        List<DriverVehicle> existing = store.listActiveByDriver(organizationId, driverSubjectId);
        boolean isDefault = makeDefault || existing.isEmpty();
        if (isDefault) {
            clearDefaults(existing, now);
        }

        DriverVehicle created = new DriverVehicle(
                "veh_" + UUID.randomUUID().toString().replace("-", ""),
                organizationId.trim(),
                driverSubjectId.trim(),
                displayName.trim(),
                blankToNull(connectorStandard),
                powerType,
                null,
                VehicleAttributeSource.USER_DECLARED,
                isDefault,
                DriverVehicleStatus.ACTIVE,
                now,
                now,
                null
        );
        return store.save(created);
    }

    public DriverVehicle setDefault(String vehicleId, String organizationId, String driverSubjectId) {
        DriverVehicle vehicle = requireOwnedActive(vehicleId, organizationId, driverSubjectId);
        Instant now = clock.instant();
        clearDefaults(store.listActiveByDriver(organizationId, driverSubjectId), now);
        DriverVehicle updated = new DriverVehicle(
                vehicle.id(),
                vehicle.organizationId(),
                vehicle.driverSubjectId(),
                vehicle.displayName(),
                vehicle.connectorStandard(),
                vehicle.powerType(),
                vehicle.catalogueEntryId(),
                vehicle.attributeSource(),
                true,
                vehicle.status(),
                vehicle.createdAt(),
                now,
                null
        );
        return store.save(updated);
    }

    public DriverVehicle softDelete(String vehicleId, String organizationId, String driverSubjectId) {
        DriverVehicle vehicle = requireOwnedActive(vehicleId, organizationId, driverSubjectId);
        Instant now = clock.instant();
        DriverVehicle deleted = new DriverVehicle(
                vehicle.id(),
                vehicle.organizationId(),
                vehicle.driverSubjectId(),
                vehicle.displayName(),
                vehicle.connectorStandard(),
                vehicle.powerType(),
                vehicle.catalogueEntryId(),
                vehicle.attributeSource(),
                false,
                DriverVehicleStatus.DELETED,
                vehicle.createdAt(),
                now,
                now
        );
        store.save(deleted);

        if (vehicle.isDefault()) {
            List<DriverVehicle> remaining = store.listActiveByDriver(organizationId, driverSubjectId);
            if (!remaining.isEmpty()) {
                DriverVehicle next = remaining.get(0);
                store.save(new DriverVehicle(
                        next.id(), next.organizationId(), next.driverSubjectId(), next.displayName(),
                        next.connectorStandard(), next.powerType(), next.catalogueEntryId(),
                        next.attributeSource(), true, next.status(), next.createdAt(), now, null
                ));
            }
        }
        return deleted;
    }

    public List<DriverVehicle> listActive(String organizationId, String driverSubjectId) {
        return store.listActiveByDriver(organizationId, driverSubjectId);
    }

    public DriverVehicle getOwnedActive(String vehicleId, String organizationId, String driverSubjectId) {
        return requireOwnedActive(vehicleId, organizationId, driverSubjectId);
    }

    private DriverVehicle requireOwnedActive(String vehicleId, String organizationId, String driverSubjectId) {
        requireNonBlank(vehicleId, "vehicleId");
        requireNonBlank(organizationId, "organizationId");
        requireNonBlank(driverSubjectId, "driverSubjectId");
        DriverVehicle vehicle = store.findById(vehicleId)
                .orElseThrow(() -> new VehicleAccessDeniedException("Vehicle not found"));
        if (!vehicle.organizationId().equals(organizationId)
                || !vehicle.driverSubjectId().equals(driverSubjectId)
                || !vehicle.isActive()) {
            throw new VehicleAccessDeniedException("Vehicle not owned by driver or not active");
        }
        return vehicle;
    }

    private void clearDefaults(List<DriverVehicle> vehicles, Instant now) {
        for (DriverVehicle vehicle : vehicles) {
            if (vehicle.isDefault()) {
                store.save(new DriverVehicle(
                        vehicle.id(), vehicle.organizationId(), vehicle.driverSubjectId(), vehicle.displayName(),
                        vehicle.connectorStandard(), vehicle.powerType(), vehicle.catalogueEntryId(),
                        vehicle.attributeSource(), false, vehicle.status(), vehicle.createdAt(), now, null
                ));
            }
        }
    }

    private static String blankToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }

    private static void requireNonBlank(String value, String name) {
        Objects.requireNonNull(value, name);
        if (value.isBlank()) {
            throw new IllegalArgumentException(name + " must not be blank");
        }
    }
}
