package com.voltgrid.station.messaging.outbox;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface OutboxEventRepository
        extends JpaRepository<
                OutboxEventEntity,
                UUID
        > {

    @Query(
            value =
                    """
                    SELECT e.*
                    FROM outbox_events e
                    WHERE e.published_at IS NULL
                      AND e.retry_count < 5
                      AND (
                            e.last_attempted_at IS NULL
                            OR e.last_attempted_at
                                + (power(2, e.retry_count - 1) * interval '500 millisecond')
                                <= NOW()
                      )
                      AND NOT EXISTS (
                            SELECT 1
                            FROM outbox_events earlier
                            WHERE earlier.aggregate_id = e.aggregate_id
                              AND earlier.published_at IS NULL
                              AND (
                                    earlier.created_at < e.created_at
                                    OR (
                                          earlier.created_at = e.created_at
                                          AND earlier.id < e.id
                                    )
                              )
                      )
                    ORDER BY e.created_at ASC, e.id ASC
                    FOR UPDATE OF e SKIP LOCKED
                    LIMIT 1
                    """,
            nativeQuery = true
    )
    Optional<OutboxEventEntity>
    findNextUnpublishedForUpdate();

    long countByPublishedAtIsNull();

    long countByPublishedAtIsNullAndRetryCountGreaterThanEqual(int retryCount);

    @Modifying
    @Query(
            value =
                    """
                    UPDATE outbox_events
                    SET retry_count = 0,
                        last_error = NULL,
                        last_attempted_at = NULL
                    WHERE published_at IS NULL
                      AND retry_count >= 5
                    """,
            nativeQuery = true
    )
    int resetQuarantinedEvents();

    @Modifying
    @Query(
            value =
                    """
                    UPDATE outbox_events
                    SET retry_count = 0,
                        last_error = NULL,
                        last_attempted_at = NULL
                    WHERE id = :eventId
                      AND published_at IS NULL
                      AND retry_count >= 5
                    """,
            nativeQuery = true
    )
    int resetQuarantinedEvent(@Param("eventId") UUID eventId);

    @Query("""
            SELECT COUNT(e) FROM OutboxEventEntity e
            WHERE e.publishedAt IS NOT NULL
              AND e.publishedAt < :cutoff
            """)
    long countByPublishedAtBefore(@Param("cutoff") Instant cutoff);

    @Modifying
    @Query("""
            DELETE FROM OutboxEventEntity e
            WHERE e.publishedAt IS NOT NULL
              AND e.publishedAt < :cutoff
            """)
    int deleteByPublishedAtBefore(@Param("cutoff") Instant cutoff);
}
