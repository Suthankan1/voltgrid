package com.voltgrid.station.infrastructure.persistence.jpa;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface SiteSolarBessSnapshotJpaRepository extends JpaRepository<SiteSolarBessSnapshotEntity, String> {

    Optional<SiteSolarBessSnapshotEntity> findFirstBySiteIdOrderByObservedAtDescCreatedAtDesc(String siteId);
}
