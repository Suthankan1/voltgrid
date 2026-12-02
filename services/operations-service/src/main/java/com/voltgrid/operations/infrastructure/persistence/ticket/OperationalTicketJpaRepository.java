package com.voltgrid.operations.infrastructure.persistence.ticket;

import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface OperationalTicketJpaRepository extends JpaRepository<OperationalTicketEntity, String> {

    @Query(value = "SELECT nextval('operational_ticket_reference_seq')", nativeQuery = true)
    long nextReferenceNumber();

    Optional<OperationalTicketEntity> findByOrganizationIdAndIdempotencyKey(
            String organizationId,
            String idempotencyKey
    );

    Optional<OperationalTicketEntity> findByOrganizationIdAndId(String organizationId, String id);

    Optional<OperationalTicketEntity> findByOrganizationIdAndReferenceCode(
            String organizationId,
            String referenceCode
    );

    List<OperationalTicketEntity> findByOrganizationIdOrderByUpdatedAtDescIdAsc(String organizationId, Limit limit);

    // Separate ranges let PostgreSQL seek both halves of the mixed-direction keyset,
    // including a cursor deep inside a group of equal timestamps.
    @Query(value = """
            SELECT * FROM (
                (SELECT * FROM operational_tickets
                 WHERE organization_id = :org AND updated_at = :updatedAt AND id > :id
                 ORDER BY id ASC LIMIT :maxRows)
                UNION ALL
                (SELECT * FROM operational_tickets
                 WHERE organization_id = :org AND updated_at < :updatedAt
                 ORDER BY updated_at DESC, id ASC LIMIT :maxRows)
            ) page ORDER BY updated_at DESC, id ASC LIMIT :maxRows
            """, nativeQuery = true)
    List<OperationalTicketEntity> findPageAfter(@Param("org") String organizationId,
                                               @Param("updatedAt") Instant updatedAt,
                                               @Param("id") String id,
                                               @Param("maxRows") int maxRows);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            update OperationalTicketEntity t
               set t.status = :status,
                   t.assigneeSubjectId = :assigneeSubjectId,
                   t.version = :nextVersion,
                   t.updatedAt = :updatedAt,
                   t.resolvedAt = :resolvedAt,
                   t.closedAt = :closedAt
             where t.id = :id
               and t.organizationId = :organizationId
               and t.version = :expectedVersion
            """)
    int updateTransitionIfVersionMatches(
            @Param("id") String id,
            @Param("organizationId") String organizationId,
            @Param("status") String status,
            @Param("assigneeSubjectId") String assigneeSubjectId,
            @Param("nextVersion") long nextVersion,
            @Param("updatedAt") Instant updatedAt,
            @Param("resolvedAt") Instant resolvedAt,
            @Param("closedAt") Instant closedAt,
            @Param("expectedVersion") long expectedVersion
    );
}
