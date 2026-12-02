package com.voltgrid.station.infrastructure.persistence.jpa;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface WaitlistEntryJpaRepository extends JpaRepository<WaitlistEntryEntity, String> {

    Optional<WaitlistEntryEntity> findByOrganizationIdAndStationIdAndEvseIdAndDriverSubjectId(
            String organizationId,
            String stationId,
            int evseId,
            String driverSubjectId
    );

    Optional<WaitlistEntryEntity> findByOrganizationIdAndStationIdAndEvseIdAndDriverSubjectIdAndStatusIn(
            String organizationId,
            String stationId,
            int evseId,
            String driverSubjectId,
            Collection<String> statuses
    );

    List<WaitlistEntryEntity> findByOrganizationIdAndStationIdAndEvseIdAndStatusInOrderByPositionAsc(
            String organizationId,
            String stationId,
            int evseId,
            Collection<String> statuses
    );
}
