package com.voltgrid.station.infrastructure.persistence.jpa;

import com.voltgrid.station.application.load.SmartChargingStore;
import com.voltgrid.station.domain.load.SmartChargingSchedule;
import com.voltgrid.station.domain.load.SmartChargingScheduleStatus;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

/**
 * Durable ENR-02 smart charging store on Flyway V46 {@code smart_charging_schedules}.
 * Live profile dispatch remains {@code SmartChargingDispatchMode.DISABLED}.
 */
@Component
public class JpaSmartChargingStore implements SmartChargingStore {

    private final SmartChargingScheduleJpaRepository repository;

    public JpaSmartChargingStore(SmartChargingScheduleJpaRepository repository) {
        this.repository = repository;
    }

    @Override
    @Transactional
    public SmartChargingSchedule save(SmartChargingSchedule schedule) {
        Optional<SmartChargingScheduleEntity> existing = repository.findById(schedule.id());
        if (existing.isPresent()) {
            SmartChargingScheduleEntity entity = existing.get();
            entity.replaceMutableState(
                    schedule.stationId(),
                    schedule.evseId(),
                    schedule.vehicleId(),
                    schedule.departureAt(),
                    schedule.energyNeedWh(),
                    schedule.siteLimitAmps(),
                    schedule.plannedAmps(),
                    schedule.status().name(),
                    schedule.feasibilityNote(),
                    schedule.readinessGuaranteed(),
                    schedule.version(),
                    schedule.updatedAt()
            );
            return toDomain(repository.saveAndFlush(entity));
        }
        return toDomain(repository.saveAndFlush(fromDomain(schedule)));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<SmartChargingSchedule> findById(String id) {
        return repository.findById(id).map(JpaSmartChargingStore::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public List<SmartChargingSchedule> listBySite(String siteId) {
        return repository.findBySiteIdOrderByCreatedAtAsc(siteId).stream()
                .map(JpaSmartChargingStore::toDomain)
                .toList();
    }

    private static SmartChargingSchedule toDomain(SmartChargingScheduleEntity entity) {
        return new SmartChargingSchedule(
                entity.getId(),
                entity.getOrganizationId(),
                entity.getSiteId(),
                entity.getStationId(),
                entity.getEvseId(),
                entity.getVehicleId(),
                entity.getDepartureAt(),
                entity.getEnergyNeedWh(),
                entity.getSiteLimitAmps(),
                entity.getPlannedAmps(),
                SmartChargingScheduleStatus.valueOf(entity.getStatus()),
                entity.getFeasibilityNote(),
                entity.isReadinessGuaranteed(),
                entity.getVersion(),
                entity.getCreatedAt(),
                entity.getUpdatedAt()
        );
    }

    private static SmartChargingScheduleEntity fromDomain(SmartChargingSchedule schedule) {
        return new SmartChargingScheduleEntity(
                schedule.id(),
                schedule.organizationId(),
                schedule.siteId(),
                schedule.stationId(),
                schedule.evseId(),
                schedule.vehicleId(),
                schedule.departureAt(),
                schedule.energyNeedWh(),
                schedule.siteLimitAmps(),
                schedule.plannedAmps(),
                schedule.status().name(),
                schedule.feasibilityNote(),
                schedule.readinessGuaranteed(),
                schedule.version(),
                schedule.createdAt(),
                schedule.updatedAt()
        );
    }
}
