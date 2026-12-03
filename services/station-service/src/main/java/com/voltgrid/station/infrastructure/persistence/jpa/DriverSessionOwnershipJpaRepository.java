package com.voltgrid.station.infrastructure.persistence.jpa;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface DriverSessionOwnershipJpaRepository extends JpaRepository<DriverSessionOwnershipEntity, String> {

    List<DriverSessionOwnershipEntity> findByDriverSubjectIdAndOrganizationIdOrderByLinkedAtDesc(
            String driverSubjectId,
            String organizationId
    );

    boolean existsByOrganizationIdAndStationIdAndTransactionIdAndDriverSubjectId(
            String organizationId,
            String stationId,
            String transactionId,
            String driverSubjectId
    );

    List<DriverSessionOwnershipEntity> findByDriverSubjectIdOrderByLinkedAtDesc(String driverSubjectId);
}
