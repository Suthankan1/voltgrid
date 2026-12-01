package com.voltgrid.station.infrastructure.persistence.jpa;

import com.voltgrid.station.application.roaming.RoamingStore;
import com.voltgrid.station.domain.roaming.RoamingCdrReconcileRecord;
import com.voltgrid.station.domain.roaming.RoamingReconcileStatus;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

/**
 * Durable INT-02 roaming store on Flyway V55 {@code roaming_cdr_reconcile_records}.
 * Live settlement remains {@code RoamingSettlementMode.DISABLED}.
 */
@Component
public class JpaRoamingStore implements RoamingStore {

    private final RoamingCdrReconcileRecordJpaRepository repository;

    public JpaRoamingStore(RoamingCdrReconcileRecordJpaRepository repository) {
        this.repository = repository;
    }

    @Override
    @Transactional
    public RoamingCdrReconcileRecord save(RoamingCdrReconcileRecord record) {
        Optional<RoamingCdrReconcileRecordEntity> existing = repository.findById(record.id());
        if (existing.isPresent()) {
            RoamingCdrReconcileRecordEntity entity = existing.get();
            entity.replaceMutableState(
                    record.partnerPartyId(),
                    record.cdrId(),
                    record.tariffVersionId(),
                    record.expectedAmountLkr(),
                    record.partnerAmountLkr(),
                    record.status().name(),
                    record.liveSettlementAuthorized(),
                    record.note(),
                    record.version(),
                    record.updatedAt()
            );
            return toDomain(repository.saveAndFlush(entity));
        }
        return toDomain(repository.saveAndFlush(fromDomain(record)));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<RoamingCdrReconcileRecord> findById(String id) {
        return repository.findById(id).map(JpaRoamingStore::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public List<RoamingCdrReconcileRecord> listByOrganization(String organizationId) {
        return repository.findByOrganizationIdOrderByCreatedAtAsc(organizationId).stream()
                .map(JpaRoamingStore::toDomain)
                .toList();
    }

    private static RoamingCdrReconcileRecord toDomain(RoamingCdrReconcileRecordEntity entity) {
        return new RoamingCdrReconcileRecord(
                entity.getId(),
                entity.getOrganizationId(),
                entity.getPartnerPartyId(),
                entity.getCdrId(),
                entity.getTariffVersionId(),
                entity.getExpectedAmountLkr(),
                entity.getPartnerAmountLkr(),
                RoamingReconcileStatus.valueOf(entity.getStatus()),
                entity.isLiveSettlementAuthorized(),
                entity.getNote(),
                entity.getVersion(),
                entity.getCreatedAt(),
                entity.getUpdatedAt()
        );
    }

    private static RoamingCdrReconcileRecordEntity fromDomain(RoamingCdrReconcileRecord record) {
        return new RoamingCdrReconcileRecordEntity(
                record.id(),
                record.organizationId(),
                record.partnerPartyId(),
                record.cdrId(),
                record.tariffVersionId(),
                record.expectedAmountLkr(),
                record.partnerAmountLkr(),
                record.status().name(),
                record.liveSettlementAuthorized(),
                record.note(),
                record.version(),
                record.createdAt(),
                record.updatedAt()
        );
    }
}
