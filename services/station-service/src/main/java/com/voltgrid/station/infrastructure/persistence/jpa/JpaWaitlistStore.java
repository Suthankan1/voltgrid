package com.voltgrid.station.infrastructure.persistence.jpa;

import com.voltgrid.station.application.waitlist.WaitlistStore;
import com.voltgrid.station.domain.waitlist.WaitlistEntry;
import com.voltgrid.station.domain.waitlist.WaitlistStatus;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Durable DRV-09 waitlist store on Flyway V45 {@code waitlist_entries}.
 * Guaranteed start remains DISABLED at {@code WaitlistService}.
 */
@Component
public class JpaWaitlistStore implements WaitlistStore {

    private static final Set<String> ACTIVE = Set.of(
            WaitlistStatus.WAITING.name(),
            WaitlistStatus.NOTIFIED.name()
    );

    private final WaitlistEntryJpaRepository repository;

    public JpaWaitlistStore(WaitlistEntryJpaRepository repository) {
        this.repository = repository;
    }

    @Override
    @Transactional
    public WaitlistEntry save(WaitlistEntry entry) {
        Optional<WaitlistEntryEntity> byId = repository.findById(entry.id());
        if (byId.isPresent()) {
            WaitlistEntryEntity entity = byId.get();
            entity.replaceState(
                    entry.position(),
                    entry.status().name(),
                    entry.expiresAt(),
                    entry.etaSeconds(),
                    entry.etaSampleSize(),
                    entry.etaUncertain(),
                    entry.updatedAt()
            );
            return toDomain(repository.saveAndFlush(entity));
        }

        // Unique (org, station, evse, driver) is not status-scoped; reuse row for re-join after cancel/expire.
        Optional<WaitlistEntryEntity> byDriver = repository.findByOrganizationIdAndStationIdAndEvseIdAndDriverSubjectId(
                entry.organizationId(),
                entry.stationId(),
                entry.evseId(),
                entry.driverSubjectId()
        );
        if (byDriver.isPresent()) {
            WaitlistEntryEntity entity = byDriver.get();
            entity.replaceState(
                    entry.position(),
                    entry.status().name(),
                    entry.expiresAt(),
                    entry.etaSeconds(),
                    entry.etaSampleSize(),
                    entry.etaUncertain(),
                    entry.updatedAt()
            );
            return toDomain(repository.saveAndFlush(entity));
        }

        return toDomain(repository.saveAndFlush(fromDomain(entry)));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<WaitlistEntry> findById(String id) {
        return repository.findById(id).map(JpaWaitlistStore::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<WaitlistEntry> findActive(
            String organizationId,
            String stationId,
            int evseId,
            String driverSubjectId
    ) {
        return repository.findByOrganizationIdAndStationIdAndEvseIdAndDriverSubjectIdAndStatusIn(
                        organizationId, stationId, evseId, driverSubjectId, ACTIVE)
                .map(JpaWaitlistStore::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public List<WaitlistEntry> listActive(String organizationId, String stationId, int evseId) {
        return repository.findByOrganizationIdAndStationIdAndEvseIdAndStatusInOrderByPositionAsc(organizationId, stationId, evseId, ACTIVE)
                .stream()
                .map(JpaWaitlistStore::toDomain)
                .toList();
    }

    private static WaitlistEntry toDomain(WaitlistEntryEntity entity) {
        return new WaitlistEntry(
                entity.getId(),
                entity.getOrganizationId(),
                entity.getDriverSubjectId(),
                entity.getStationId(),
                entity.getEvseId(),
                entity.getPosition(),
                WaitlistStatus.valueOf(entity.getStatus()),
                entity.getExpiresAt(),
                entity.getEtaSeconds(),
                entity.getEtaSampleSize(),
                entity.isEtaUncertain(),
                entity.getCreatedAt(),
                entity.getUpdatedAt()
        );
    }

    private static WaitlistEntryEntity fromDomain(WaitlistEntry entry) {
        return new WaitlistEntryEntity(
                entry.id(),
                entry.organizationId(),
                entry.driverSubjectId(),
                entry.stationId(),
                entry.evseId(),
                entry.position(),
                entry.status().name(),
                entry.expiresAt(),
                entry.etaSeconds(),
                entry.etaSampleSize(),
                entry.etaUncertain(),
                entry.createdAt(),
                entry.updatedAt()
        );
    }
}
