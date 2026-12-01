package com.voltgrid.station.infrastructure.persistence.jpa;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ReservationJpaRepository extends JpaRepository<ReservationEntity, String> {

    Optional<ReservationEntity> findByOrganizationIdAndIdempotencyKey(String organizationId, String idempotencyKey);

    List<ReservationEntity> findByOrganizationIdAndStationIdAndEvseIdOrderByWindowStartAsc(
            String organizationId,
            String stationId,
            int evseId
    );

    List<ReservationEntity> findByOrganizationIdAndDriverSubjectIdOrderByWindowStartDesc(
            String organizationId,
            String driverSubjectId
    );
}
