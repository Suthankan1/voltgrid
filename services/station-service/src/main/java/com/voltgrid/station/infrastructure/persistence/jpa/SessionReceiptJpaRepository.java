package com.voltgrid.station.infrastructure.persistence.jpa;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface SessionReceiptJpaRepository extends JpaRepository<SessionReceiptEntity, String> {

    Optional<SessionReceiptEntity> findByOrganizationIdAndStationIdAndTransactionIdAndLifecycleStatusAndAdjustsReceiptIdIsNull(
            String organizationId,
            String stationId,
            String transactionId,
            String lifecycleStatus
    );
}
