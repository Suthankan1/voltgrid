package com.voltgrid.station.infrastructure.persistence.jpa;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SiteHostAssignmentJpaRepository extends JpaRepository<SiteHostAssignmentEntity, String> {

    Optional<SiteHostAssignmentEntity> findByOrganizationIdAndSiteIdAndUserId(
            String organizationId,
            String siteId,
            String userId
    );

    List<SiteHostAssignmentEntity> findByOrganizationIdAndUserIdAndStatusOrderBySiteIdAsc(
            String organizationId,
            String userId,
            String status
    );

    List<SiteHostAssignmentEntity> findByOrganizationIdAndSiteIdAndStatusOrderByUserIdAsc(
            String organizationId,
            String siteId,
            String status
    );
}
