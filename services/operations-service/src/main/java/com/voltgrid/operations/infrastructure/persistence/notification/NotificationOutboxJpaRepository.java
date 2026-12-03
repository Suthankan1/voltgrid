package com.voltgrid.operations.infrastructure.persistence.notification;

import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface NotificationOutboxJpaRepository extends JpaRepository<NotificationOutboxEntity, String> {

    Optional<NotificationOutboxEntity> findByOrganizationIdAndIdempotencyKey(
            String organizationId,
            String idempotencyKey
    );

    List<NotificationOutboxEntity> findByOrganizationIdOrderByCreatedAtDescIdAsc(String organizationId, Limit limit);

    // Separate ranges let PostgreSQL seek both halves of the mixed-direction keyset,
    // including a cursor deep inside a group of equal timestamps.
    @Query(value = """
            SELECT * FROM (
                (SELECT * FROM notification_outbox
                 WHERE organization_id = :org AND created_at = :createdAt AND id > :id
                 ORDER BY id ASC LIMIT :maxRows)
                UNION ALL
                (SELECT * FROM notification_outbox
                 WHERE organization_id = :org AND created_at < :createdAt
                 ORDER BY created_at DESC, id ASC LIMIT :maxRows)
            ) page ORDER BY created_at DESC, id ASC LIMIT :maxRows
            """, nativeQuery = true)
    List<NotificationOutboxEntity> findPageAfter(@Param("org") String organizationId,
                                               @Param("createdAt") Instant createdAt,
                                               @Param("id") String id,
                                               @Param("maxRows") int maxRows);
}
