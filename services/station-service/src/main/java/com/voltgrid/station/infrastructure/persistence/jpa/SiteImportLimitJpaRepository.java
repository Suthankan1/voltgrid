package com.voltgrid.station.infrastructure.persistence.jpa;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface SiteImportLimitJpaRepository extends JpaRepository<SiteImportLimitEntity, String> {

    Optional<SiteImportLimitEntity> findFirstBySiteIdAndStatusOrderByVersionDesc(String siteId, String status);
}
