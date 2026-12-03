package com.voltgrid.station.infrastructure.persistence.jpa;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.time.Instant;

import java.util.List;

public interface DriverSessionOwnershipJpaRepository extends JpaRepository<DriverSessionOwnershipEntity, String> {

    @Modifying
    @Query(value = """
            INSERT INTO driver_session_ownership (
                id, organization_id, driver_subject_id, station_id, transaction_id, linked_at,
                linkage_source, authorization_token_fingerprint
            )
            SELECT :id, :organizationId, :driverSubjectId, station.id, :transactionId, :linkedAt,
                   'REMOTE_START_ACCEPT', :tokenFingerprint
            FROM charging_stations station
            WHERE station.id = :stationId AND station.organization_id = :organizationId
            ON CONFLICT (organization_id, station_id, transaction_id) DO NOTHING
            """, nativeQuery = true)
    void linkObservedRemoteStart(String id, String organizationId, String driverSubjectId,
                                 String stationId, String transactionId, Instant linkedAt, String tokenFingerprint);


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
