package com.voltgrid.station.infrastructure.persistence.jpa;

import com.voltgrid.station.application.vehicle.DriverVehicleStore;
import com.voltgrid.station.domain.evse.ConnectorPowerType;
import com.voltgrid.station.domain.vehicle.DriverVehicle;
import com.voltgrid.station.domain.vehicle.DriverVehicleStatus;
import com.voltgrid.station.domain.vehicle.VehicleAttributeSource;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

/**
 * Durable DRV-03 driver vehicle store on Flyway V36 {@code driver_vehicles}.
 * Verified catalogue promotion remains {@code VehicleCatalogueMode.UNVERIFIED_ONLY} at {@code DriverVehicleService}.
 */
@Component
public class JpaDriverVehicleStore implements DriverVehicleStore {

    private final DriverVehicleJpaRepository repository;

    public JpaDriverVehicleStore(DriverVehicleJpaRepository repository) {
        this.repository = repository;
    }

    @Override
    @Transactional
    public DriverVehicle save(DriverVehicle vehicle) {
        Optional<DriverVehicleEntity> existing = repository.findById(vehicle.id());
        if (existing.isPresent()) {
            DriverVehicleEntity entity = existing.get();
            entity.replaceMutableState(
                    vehicle.displayName(),
                    vehicle.connectorStandard(),
                    powerTypeName(vehicle.powerType()),
                    vehicle.catalogueEntryId(),
                    vehicle.attributeSource().name(),
                    vehicle.isDefault(),
                    vehicle.status().name(),
                    vehicle.updatedAt(),
                    vehicle.deletedAt()
            );
            return toDomain(repository.saveAndFlush(entity));
        }
        return toDomain(repository.saveAndFlush(fromDomain(vehicle)));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<DriverVehicle> findById(String vehicleId) {
        return repository.findById(vehicleId).map(JpaDriverVehicleStore::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public List<DriverVehicle> listActiveByDriver(String organizationId, String driverSubjectId) {
        return repository.findByOrganizationIdAndDriverSubjectIdAndStatusOrderByDisplayNameAscIdAsc(
                        organizationId,
                        driverSubjectId,
                        DriverVehicleStatus.ACTIVE.name()
                )
                .stream()
                .map(JpaDriverVehicleStore::toDomain)
                .toList();
    }

    private static DriverVehicle toDomain(DriverVehicleEntity entity) {
        return new DriverVehicle(
                entity.getId(),
                entity.getOrganizationId(),
                entity.getDriverSubjectId(),
                entity.getDisplayName(),
                entity.getConnectorStandard(),
                powerType(entity.getPowerType()),
                entity.getCatalogueEntryId(),
                VehicleAttributeSource.valueOf(entity.getAttributeSource()),
                entity.isDefaultVehicle(),
                DriverVehicleStatus.valueOf(entity.getStatus()),
                entity.getCreatedAt(),
                entity.getUpdatedAt(),
                entity.getDeletedAt()
        );
    }

    private static DriverVehicleEntity fromDomain(DriverVehicle vehicle) {
        return new DriverVehicleEntity(
                vehicle.id(),
                vehicle.organizationId(),
                vehicle.driverSubjectId(),
                vehicle.displayName(),
                vehicle.connectorStandard(),
                powerTypeName(vehicle.powerType()),
                vehicle.catalogueEntryId(),
                vehicle.attributeSource().name(),
                vehicle.isDefault(),
                vehicle.status().name(),
                vehicle.createdAt(),
                vehicle.updatedAt(),
                vehicle.deletedAt()
        );
    }

    private static String powerTypeName(ConnectorPowerType powerType) {
        return powerType == null ? null : powerType.name();
    }

    private static ConnectorPowerType powerType(String value) {
        return value == null ? null : ConnectorPowerType.valueOf(value);
    }
}
