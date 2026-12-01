package com.voltgrid.station.infrastructure.persistence.jpa;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SiteAccessibilitySurveyJpaRepository extends JpaRepository<SiteAccessibilitySurveyEntity, String> {

    Optional<SiteAccessibilitySurveyEntity> findFirstByOrganizationIdAndSiteIdAndStatusOrderBySurveyAtDesc(
            String organizationId,
            String siteId,
            String status
    );

    List<SiteAccessibilitySurveyEntity> findByOrganizationIdAndStatusOrderBySurveyAtDesc(
            String organizationId,
            String status
    );
}
