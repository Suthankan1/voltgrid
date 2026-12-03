package com.voltgrid.operations.infrastructure.persistence.ticket;

import com.voltgrid.operations.application.CollectionPosition;
import com.voltgrid.operations.application.ticket.InvalidTicketTransitionException;
import com.voltgrid.operations.application.ticket.OperationalTicketStore;
import com.voltgrid.operations.domain.ticket.OperationalTicket;
import com.voltgrid.operations.domain.ticket.OperationalTicketSeverity;
import com.voltgrid.operations.domain.ticket.OperationalTicketSource;
import com.voltgrid.operations.domain.ticket.OperationalTicketStatus;
import com.voltgrid.operations.domain.ticket.OperationalTicketTransition;
import org.springframework.data.domain.Limit;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;


/**
 * Durable OPS-02 ticket store backed by PostgreSQL.
 * Partner/OCPI/payment activation remains DISABLED at the service layer.
 */
@Component
public class JpaOperationalTicketStore implements OperationalTicketStore {

    private final OperationalTicketJpaRepository tickets;
    private final OperationalTicketTransitionJpaRepository transitions;

    public JpaOperationalTicketStore(
            OperationalTicketJpaRepository tickets,
            OperationalTicketTransitionJpaRepository transitions
    ) {
        this.tickets = tickets;
        this.transitions = transitions;
    }

    @Override
    @Transactional
    public long nextReferenceNumber() {
        return tickets.nextReferenceNumber();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<OperationalTicket> findByIdempotencyKey(String organizationId, String idempotencyKey) {
        return tickets.findByOrganizationIdAndIdempotencyKey(organizationId, idempotencyKey)
                .map(JpaOperationalTicketStore::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<OperationalTicket> findById(String organizationId, String ticketId) {
        return tickets.findByOrganizationIdAndId(organizationId, ticketId)
                .map(JpaOperationalTicketStore::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<OperationalTicket> findByReference(String organizationId, String referenceCode) {
        return tickets.findByOrganizationIdAndReferenceCode(organizationId, referenceCode)
                .map(JpaOperationalTicketStore::toDomain);
    }

    @Override
    @Transactional
    public void saveNew(OperationalTicket ticket, OperationalTicketTransition createdTransition) {
        if (tickets.existsById(ticket.id())) {
            throw new IllegalStateException("ticket already exists: " + ticket.id());
        }
        try {
            tickets.saveAndFlush(fromDomain(ticket));
            transitions.saveAndFlush(fromDomain(createdTransition));
        } catch (DataIntegrityViolationException conflict) {
            throw new IllegalStateException("idempotency or reference conflict", conflict);
        }
    }

    @Override
    @Transactional
    public void saveTransition(OperationalTicket ticket, OperationalTicketTransition transition) {
        long expectedVersion = ticket.version() - 1;
        if (expectedVersion < 0) {
            throw new InvalidTicketTransitionException("stale ticket version on save");
        }
        int updated = tickets.updateTransitionIfVersionMatches(
                ticket.id(),
                ticket.organizationId(),
                ticket.status().name(),
                ticket.assigneeSubjectId(),
                ticket.version(),
                ticket.updatedAt(),
                ticket.resolvedAt(),
                ticket.closedAt(),
                expectedVersion
        );
        if (updated != 1) {
            throw new InvalidTicketTransitionException("stale ticket version on save");
        }
        transitions.saveAndFlush(fromDomain(transition));
    }

    @Override
    @Transactional(readOnly = true)
    public List<OperationalTicket> listPage(String organizationId, CollectionPosition after, int limit) {
        var rows = after == null
                ? tickets.findByOrganizationIdOrderByUpdatedAtDescIdAsc(organizationId, Limit.of(limit))
                : tickets.findPageAfter(organizationId, after.timestamp(), after.id(), limit);
        return rows.stream()
                .map(JpaOperationalTicketStore::toDomain)
                .toList();
    }

    private static OperationalTicket toDomain(OperationalTicketEntity entity) {
        return new OperationalTicket(
                entity.getId(),
                entity.getOrganizationId(),
                entity.getReferenceCode(),
                OperationalTicketSource.valueOf(entity.getSource()),
                OperationalTicketSeverity.valueOf(entity.getSeverity()),
                OperationalTicketStatus.valueOf(entity.getStatus()),
                entity.getStationId(),
                entity.getTransactionId(),
                entity.getConnectorKey(),
                entity.getSubject(),
                entity.getDetails(),
                entity.getOwnerSubjectId(),
                entity.getAssigneeSubjectId(),
                entity.getIdempotencyKey(),
                entity.getVersion(),
                entity.getCreatedAt(),
                entity.getUpdatedAt(),
                entity.getResolvedAt(),
                entity.getClosedAt()
        );
    }

    private static OperationalTicketEntity fromDomain(OperationalTicket ticket) {
        return new OperationalTicketEntity(
                ticket.id(),
                ticket.organizationId(),
                ticket.referenceCode(),
                ticket.source().name(),
                ticket.severity().name(),
                ticket.status().name(),
                ticket.stationId(),
                ticket.transactionId(),
                ticket.connectorKey(),
                ticket.subject(),
                ticket.details(),
                ticket.ownerSubjectId(),
                ticket.assigneeSubjectId(),
                ticket.idempotencyKey(),
                ticket.version(),
                ticket.createdAt(),
                ticket.updatedAt(),
                ticket.resolvedAt(),
                ticket.closedAt()
        );
    }

    private static OperationalTicketTransitionEntity fromDomain(OperationalTicketTransition transition) {
        return new OperationalTicketTransitionEntity(
                transition.id(),
                transition.ticketId(),
                transition.organizationId(),
                transition.fromStatus() == null ? null : transition.fromStatus().name(),
                transition.toStatus().name(),
                transition.actorSubjectId(),
                transition.note(),
                transition.createdAt()
        );
    }
}
