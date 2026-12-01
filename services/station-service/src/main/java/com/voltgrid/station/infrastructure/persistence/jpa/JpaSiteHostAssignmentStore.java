package com.voltgrid.station.infrastructure.persistence.jpa;

import com.voltgrid.station.application.host.SiteHostAssignmentStore;
import com.voltgrid.station.domain.host.SiteHostAssignment;
import com.voltgrid.station.domain.host.SiteHostAssignmentStatus;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

/**
 * Durable HOST-01 site-host assignment store on Flyway V34 {@code site_host_assignments}.
 * Host finance views remain DISABLED at {@code HostPortalQueryService}.
 */
@Component
public class JpaSiteHostAssignmentStore implements SiteHostAssignmentStore {

    private final SiteHostAssignmentJpaRepository repository;

    public JpaSiteHostAssignmentStore(SiteHostAssignmentJpaRepository repository) {
        this.repository = repository;
    }

    @Override
    @Transactional
    public SiteHostAssignment save(SiteHostAssignment assignment) {
        Optional<SiteHostAssignmentEntity> existing = repository.findById(assignment.id());
        if (existing.isPresent()) {
            SiteHostAssignmentEntity entity = existing.get();
            entity.replaceMutableState(
                    assignment.status().name(),
                    assignment.assignedAt(),
                    assignment.revokedAt(),
                    assignment.assignedBy(),
                    assignment.updatedAt()
            );
            return toDomain(repository.saveAndFlush(entity));
        }
        return toDomain(repository.saveAndFlush(fromDomain(assignment)));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<SiteHostAssignment> findByOrgSiteUser(String organizationId, String siteId, String userId) {
        return repository.findByOrganizationIdAndSiteIdAndUserId(organizationId, siteId, userId)
                .map(JpaSiteHostAssignmentStore::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public List<SiteHostAssignment> listActiveByOrgUser(String organizationId, String userId) {
        return repository.findByOrganizationIdAndUserIdAndStatusOrderBySiteIdAsc(
                        organizationId,
                        userId,
                        SiteHostAssignmentStatus.ACTIVE.name()
                )
                .stream()
                .map(JpaSiteHostAssignmentStore::toDomain)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<SiteHostAssignment> listActiveByOrgSite(String organizationId, String siteId) {
        return repository.findByOrganizationIdAndSiteIdAndStatusOrderByUserIdAsc(
                        organizationId,
                        siteId,
                        SiteHostAssignmentStatus.ACTIVE.name()
                )
                .stream()
                .map(JpaSiteHostAssignmentStore::toDomain)
                .toList();
    }

    private static SiteHostAssignment toDomain(SiteHostAssignmentEntity entity) {
        return new SiteHostAssignment(
                entity.getId(),
                entity.getOrganizationId(),
                entity.getSiteId(),
                entity.getUserId(),
                SiteHostAssignmentStatus.valueOf(entity.getStatus()),
                entity.getAssignedAt(),
                entity.getRevokedAt(),
                entity.getAssignedBy(),
                entity.getCreatedAt(),
                entity.getUpdatedAt()
        );
    }

    private static SiteHostAssignmentEntity fromDomain(SiteHostAssignment assignment) {
        return new SiteHostAssignmentEntity(
                assignment.id(),
                assignment.organizationId(),
                assignment.siteId(),
                assignment.userId(),
                assignment.status().name(),
                assignment.assignedAt(),
                assignment.revokedAt(),
                assignment.assignedBy(),
                assignment.createdAt(),
                assignment.updatedAt()
        );
    }
}
