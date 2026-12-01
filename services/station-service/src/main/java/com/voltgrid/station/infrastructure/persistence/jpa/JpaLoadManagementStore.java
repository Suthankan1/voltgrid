package com.voltgrid.station.infrastructure.persistence.jpa;

import com.voltgrid.station.application.load.LoadManagementStore;
import com.voltgrid.station.domain.load.SiteImportLimit;
import com.voltgrid.station.domain.load.StaticLoadAllocation;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

/**
 * Durable ENR-01 load store on Flyway V43 site import/allocation tables.
 * Dynamic remote control remains {@code DynamicLoadControlMode.DISABLED}.
 */
@Component
public class JpaLoadManagementStore implements LoadManagementStore {

    private final SiteImportLimitJpaRepository limitRepository;
    private final StaticLoadAllocationJpaRepository allocationRepository;

    public JpaLoadManagementStore(
            SiteImportLimitJpaRepository limitRepository,
            StaticLoadAllocationJpaRepository allocationRepository
    ) {
        this.limitRepository = limitRepository;
        this.allocationRepository = allocationRepository;
    }

    @Override
    @Transactional
    public SiteImportLimit saveLimit(SiteImportLimit limit) {
        Optional<SiteImportLimitEntity> existing = limitRepository.findById(limit.id());
        try {
            if (existing.isPresent()) {
                SiteImportLimitEntity entity = existing.get();
                entity.replaceMutableState(
                        limit.limitAmps(),
                        limit.phaseCount(),
                        limit.source(),
                        limit.approvedBy(),
                        limit.effectiveFrom(),
                        limit.effectiveTo(),
                        limit.status()
                );
                return toLimit(limitRepository.saveAndFlush(entity));
            }
            return toLimit(limitRepository.saveAndFlush(fromLimit(limit)));
        } catch (DataIntegrityViolationException conflict) {
            throw new IllegalArgumentException("site import limit version conflict", conflict);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<SiteImportLimit> findActiveLimit(String siteId) {
        return limitRepository.findFirstBySiteIdAndStatusOrderByVersionDesc(siteId, "ACTIVE")
                .map(JpaLoadManagementStore::toLimit);
    }

    @Override
    @Transactional
    public StaticLoadAllocation saveAllocation(StaticLoadAllocation allocation) {
        Optional<StaticLoadAllocationEntity> existing = allocationRepository.findById(allocation.id());
        try {
            if (existing.isPresent()) {
                StaticLoadAllocationEntity entity = existing.get();
                entity.replaceMutableState(allocation.allocatedAmps());
                return toAllocation(allocationRepository.saveAndFlush(entity));
            }
            return toAllocation(allocationRepository.saveAndFlush(fromAllocation(allocation)));
        } catch (DataIntegrityViolationException conflict) {
            throw new IllegalArgumentException("static load allocation already exists for EVSE", conflict);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public List<StaticLoadAllocation> listAllocations(String siteId, String importLimitId) {
        return allocationRepository.findBySiteIdAndImportLimitId(siteId, importLimitId).stream()
                .map(JpaLoadManagementStore::toAllocation)
                .toList();
    }

    private static SiteImportLimit toLimit(SiteImportLimitEntity entity) {
        return new SiteImportLimit(
                entity.getId(),
                entity.getOrganizationId(),
                entity.getSiteId(),
                entity.getVersion(),
                entity.getLimitAmps(),
                entity.getPhaseCount(),
                entity.getSource(),
                entity.getApprovedBy(),
                entity.getEffectiveFrom(),
                entity.getEffectiveTo(),
                entity.getStatus(),
                entity.getCreatedAt()
        );
    }

    private static SiteImportLimitEntity fromLimit(SiteImportLimit limit) {
        return new SiteImportLimitEntity(
                limit.id(),
                limit.organizationId(),
                limit.siteId(),
                limit.version(),
                limit.limitAmps(),
                limit.phaseCount(),
                limit.source(),
                limit.approvedBy(),
                limit.effectiveFrom(),
                limit.effectiveTo(),
                limit.status(),
                limit.createdAt()
        );
    }

    private static StaticLoadAllocation toAllocation(StaticLoadAllocationEntity entity) {
        return new StaticLoadAllocation(
                entity.getId(),
                entity.getOrganizationId(),
                entity.getSiteId(),
                entity.getImportLimitId(),
                entity.getStationId(),
                entity.getEvseId(),
                entity.getAllocatedAmps(),
                entity.getCreatedAt()
        );
    }

    private static StaticLoadAllocationEntity fromAllocation(StaticLoadAllocation allocation) {
        return new StaticLoadAllocationEntity(
                allocation.id(),
                allocation.organizationId(),
                allocation.siteId(),
                allocation.importLimitId(),
                allocation.stationId(),
                allocation.evseId(),
                allocation.allocatedAmps(),
                allocation.createdAt()
        );
    }
}
