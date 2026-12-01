package com.voltgrid.station.infrastructure.persistence.jpa;

import com.voltgrid.station.application.settlement.SettlementStore;
import com.voltgrid.station.domain.settlement.SettlementExportJob;
import com.voltgrid.station.domain.settlement.SettlementPeriodSnapshot;
import com.voltgrid.station.domain.settlement.SettlementScopeType;
import com.voltgrid.station.domain.settlement.SettlementSnapshotStatus;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/**
 * Durable ADM-05 settlement store on Flyway V39.
 * CSV body is ephemeral (not in schema); content SHA-256 is persisted.
 * Roaming export remains {@code RoamingExportMode.DISABLED}.
 */
@Component
public class JpaSettlementStore implements SettlementStore {

    private final SettlementPeriodSnapshotJpaRepository snapshotRepository;
    private final SettlementExportJobJpaRepository exportRepository;

    public JpaSettlementStore(
            SettlementPeriodSnapshotJpaRepository snapshotRepository,
            SettlementExportJobJpaRepository exportRepository
    ) {
        this.snapshotRepository = snapshotRepository;
        this.exportRepository = exportRepository;
    }

    @Override
    @Transactional
    public SettlementPeriodSnapshot saveSnapshot(SettlementPeriodSnapshot snapshot) {
        Optional<SettlementPeriodSnapshotEntity> existing = snapshotRepository.findById(snapshot.id());
        if (existing.isPresent()) {
            SettlementPeriodSnapshotEntity entity = existing.get();
            entity.replaceMutableState(snapshot.status().name(), snapshot.closedAt());
            return toSnapshot(snapshotRepository.saveAndFlush(entity));
        }
        return toSnapshot(snapshotRepository.saveAndFlush(fromSnapshot(snapshot)));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<SettlementPeriodSnapshot> findSnapshot(String snapshotId) {
        return snapshotRepository.findById(snapshotId).map(JpaSettlementStore::toSnapshot);
    }

    @Override
    @Transactional
    public SettlementExportJob saveExport(SettlementExportJob job) {
        Optional<SettlementExportJobEntity> existing = exportRepository.findById(job.id());
        if (existing.isEmpty()) {
            exportRepository.saveAndFlush(fromExport(job));
        }
        // Preserve ephemeral csvBody for the caller; schema stores metadata + content hash only.
        return job;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<SettlementExportJob> findExport(String exportId) {
        return exportRepository.findById(exportId).map(JpaSettlementStore::toExport);
    }

    private static SettlementPeriodSnapshot toSnapshot(SettlementPeriodSnapshotEntity entity) {
        return new SettlementPeriodSnapshot(
                entity.getId(),
                entity.getOrganizationId(),
                SettlementScopeType.valueOf(entity.getScopeType()),
                entity.getScopeId(),
                entity.getPeriodStart(),
                entity.getPeriodEnd(),
                entity.getCurrency(),
                entity.getGrossMinor(),
                entity.getRefundMinor(),
                entity.getFeeMinor(),
                entity.getNetMinor(),
                entity.getSourceEntryCount(),
                entity.getMissingSourceCount(),
                SettlementSnapshotStatus.valueOf(entity.getStatus()),
                entity.getCreatedAt(),
                entity.getClosedAt()
        );
    }

    private static SettlementPeriodSnapshotEntity fromSnapshot(SettlementPeriodSnapshot snapshot) {
        return new SettlementPeriodSnapshotEntity(
                snapshot.id(),
                snapshot.organizationId(),
                snapshot.scopeType().name(),
                snapshot.scopeId(),
                snapshot.periodStart(),
                snapshot.periodEnd(),
                snapshot.currency(),
                snapshot.grossMinor(),
                snapshot.refundMinor(),
                snapshot.feeMinor(),
                snapshot.netMinor(),
                snapshot.sourceEntryCount(),
                snapshot.missingSourceCount(),
                snapshot.status().name(),
                snapshot.createdAt(),
                snapshot.closedAt()
        );
    }

    private static SettlementExportJob toExport(SettlementExportJobEntity entity) {
        return new SettlementExportJob(
                entity.getId(),
                entity.getOrganizationId(),
                entity.getSnapshotId(),
                entity.getFormat(),
                entity.getStatus(),
                entity.getRowCount(),
                entity.getContentSha256(),
                "",
                entity.getCreatedBy(),
                entity.getCreatedAt()
        );
    }

    private static SettlementExportJobEntity fromExport(SettlementExportJob job) {
        return new SettlementExportJobEntity(
                job.id(),
                job.organizationId(),
                job.snapshotId(),
                job.format(),
                job.status(),
                job.rowCount(),
                job.contentSha256(),
                job.createdBy(),
                job.createdAt()
        );
    }
}
