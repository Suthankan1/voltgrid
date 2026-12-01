package com.voltgrid.station.infrastructure.persistence.jpa;

import com.voltgrid.station.application.load.V2gStore;
import com.voltgrid.station.domain.load.V2gProgramEnrollment;
import com.voltgrid.station.domain.load.V2gProgramStatus;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

/**
 * Durable ENR-04 V2G store on Flyway V49 {@code v2g_program_enrollments}.
 * Grid export / bidirectional activation remains {@code V2gActivationMode.DISABLED}.
 */
@Component
public class JpaV2gStore implements V2gStore {

    private final V2gProgramEnrollmentJpaRepository repository;

    public JpaV2gStore(V2gProgramEnrollmentJpaRepository repository) {
        this.repository = repository;
    }

    @Override
    @Transactional
    public V2gProgramEnrollment save(V2gProgramEnrollment enrollment) {
        Optional<V2gProgramEnrollmentEntity> existing = repository.findById(enrollment.id());
        if (existing.isPresent()) {
            V2gProgramEnrollmentEntity entity = existing.get();
            entity.replaceMutableState(
                    enrollment.stationId(),
                    enrollment.evseId(),
                    enrollment.vehicleId(),
                    enrollment.utilityProgramId(),
                    enrollment.vehicleCompatible(),
                    enrollment.evseCompatible(),
                    enrollment.protocolSupportsBidirectional(),
                    enrollment.driverOptIn(),
                    enrollment.exportLimitWatts(),
                    enrollment.plannedExportWatts(),
                    enrollment.status().name(),
                    enrollment.gridExportAuthorized(),
                    enrollment.rationale(),
                    enrollment.version(),
                    enrollment.updatedAt()
            );
            return toDomain(repository.saveAndFlush(entity));
        }
        return toDomain(repository.saveAndFlush(fromDomain(enrollment)));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<V2gProgramEnrollment> findById(String id) {
        return repository.findById(id).map(JpaV2gStore::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public List<V2gProgramEnrollment> listBySite(String siteId) {
        return repository.findBySiteIdOrderByCreatedAtAsc(siteId).stream()
                .map(JpaV2gStore::toDomain)
                .toList();
    }

    private static V2gProgramEnrollment toDomain(V2gProgramEnrollmentEntity entity) {
        return new V2gProgramEnrollment(
                entity.getId(),
                entity.getOrganizationId(),
                entity.getSiteId(),
                entity.getStationId(),
                entity.getEvseId(),
                entity.getVehicleId(),
                entity.getUtilityProgramId(),
                entity.isVehicleCompatible(),
                entity.isEvseCompatible(),
                entity.isProtocolSupportsBidirectional(),
                entity.isDriverOptIn(),
                entity.getExportLimitWatts(),
                entity.getPlannedExportWatts(),
                V2gProgramStatus.valueOf(entity.getStatus()),
                entity.isGridExportAuthorized(),
                entity.getRationale(),
                entity.getVersion(),
                entity.getCreatedAt(),
                entity.getUpdatedAt()
        );
    }

    private static V2gProgramEnrollmentEntity fromDomain(V2gProgramEnrollment enrollment) {
        return new V2gProgramEnrollmentEntity(
                enrollment.id(),
                enrollment.organizationId(),
                enrollment.siteId(),
                enrollment.stationId(),
                enrollment.evseId(),
                enrollment.vehicleId(),
                enrollment.utilityProgramId(),
                enrollment.vehicleCompatible(),
                enrollment.evseCompatible(),
                enrollment.protocolSupportsBidirectional(),
                enrollment.driverOptIn(),
                enrollment.exportLimitWatts(),
                enrollment.plannedExportWatts(),
                enrollment.status().name(),
                enrollment.gridExportAuthorized(),
                enrollment.rationale(),
                enrollment.version(),
                enrollment.createdAt(),
                enrollment.updatedAt()
        );
    }
}
