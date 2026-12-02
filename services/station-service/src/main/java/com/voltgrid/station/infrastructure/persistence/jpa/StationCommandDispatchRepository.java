package com.voltgrid.station.infrastructure.persistence.jpa;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface StationCommandDispatchRepository extends JpaRepository<StationCommandDispatchEntity, UUID> {

    @Query(
            value = """
                    SELECT *
                    FROM station_command_dispatches
                    WHERE published_at IS NULL
                      AND (:includeDeferred OR next_scheduled_attempt_at IS NULL OR next_scheduled_attempt_at <= CURRENT_TIMESTAMP)
                      AND attempts < 3
                      AND (claim_owner IS NULL OR claimed_at < NOW() - INTERVAL '30 seconds')
                    ORDER BY created_at
                    FOR UPDATE SKIP LOCKED
                    LIMIT 1
                    """,
            nativeQuery = true
    )
    Optional<StationCommandDispatchEntity> lockNextRecoverable(@Param("includeDeferred") boolean includeDeferred);

    // Both peers use the database clock. The existing three-attempt limit bounds the delay.
    @Modifying
    @Query(value = """
            UPDATE station_command_dispatches
            SET next_scheduled_attempt_at = CURRENT_TIMESTAMP + attempts * INTERVAL '1 second'
            WHERE command_id = :commandId AND published_at IS NULL
            """, nativeQuery = true)
    void deferScheduledRetry(@Param("commandId") UUID commandId);

    @Query(
            value = """
                    SELECT *
                    FROM station_command_dispatches
                    WHERE published_at IS NULL
                      AND station_id = :stationId
                      AND attempts < 3
                      AND (claim_owner IS NULL OR claimed_at < NOW() - INTERVAL '30 seconds')
                    ORDER BY created_at
                    FOR UPDATE SKIP LOCKED
                    LIMIT 1
                    """,
            nativeQuery = true
    )
    Optional<StationCommandDispatchEntity> lockNextRecoverableForStation(@Param("stationId") String stationId);

    @Query(
            value = """
                    SELECT *
                    FROM station_command_dispatches
                    WHERE command_id = :commandId
                    FOR UPDATE
                    """,
            nativeQuery = true
    )
    Optional<StationCommandDispatchEntity> lockByCommandId(@Param("commandId") UUID commandId);
}
