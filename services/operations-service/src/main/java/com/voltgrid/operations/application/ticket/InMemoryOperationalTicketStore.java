package com.voltgrid.operations.application.ticket;

import com.voltgrid.operations.domain.ticket.OperationalTicket;
import com.voltgrid.operations.domain.ticket.OperationalTicketTransition;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;


/**
 * In-process OPS-02 store for unit tests only. Production wiring uses
 * {@link com.voltgrid.operations.infrastructure.persistence.ticket.JpaOperationalTicketStore}.
 */
public class InMemoryOperationalTicketStore implements OperationalTicketStore {

    private final AtomicLong referenceSequence = new AtomicLong(1);
    private final Map<String, OperationalTicket> byId = new ConcurrentHashMap<>();
    private final Map<String, String> idempotencyIndex = new ConcurrentHashMap<>();
    private final Map<String, String> referenceIndex = new ConcurrentHashMap<>();
    private final List<OperationalTicketTransition> transitions = new ArrayList<>();

    @Override
    public long nextReferenceNumber() {
        return referenceSequence.getAndIncrement();
    }

    @Override
    public Optional<OperationalTicket> findByIdempotencyKey(String organizationId, String idempotencyKey) {
        String ticketId = idempotencyIndex.get(key(organizationId, idempotencyKey));
        return ticketId == null ? Optional.empty() : Optional.ofNullable(byId.get(ticketId));
    }

    @Override
    public Optional<OperationalTicket> findById(String organizationId, String ticketId) {
        OperationalTicket ticket = byId.get(ticketId);
        if (ticket == null || !ticket.organizationId().equals(organizationId)) {
            return Optional.empty();
        }
        return Optional.of(ticket);
    }

    @Override
    public Optional<OperationalTicket> findByReference(String organizationId, String referenceCode) {
        String ticketId = referenceIndex.get(key(organizationId, referenceCode));
        return ticketId == null ? Optional.empty() : findById(organizationId, ticketId);
    }

    @Override
    public synchronized void saveNew(OperationalTicket ticket, OperationalTicketTransition createdTransition) {
        if (byId.containsKey(ticket.id())) {
            throw new IllegalStateException("ticket already exists: " + ticket.id());
        }
        String idemKey = key(ticket.organizationId(), ticket.idempotencyKey());
        if (idempotencyIndex.containsKey(idemKey)) {
            throw new IllegalStateException("idempotency conflict");
        }
        byId.put(ticket.id(), ticket);
        idempotencyIndex.put(idemKey, ticket.id());
        referenceIndex.put(key(ticket.organizationId(), ticket.referenceCode()), ticket.id());
        transitions.add(createdTransition);
    }

    @Override
    public synchronized void saveTransition(OperationalTicket ticket, OperationalTicketTransition transition) {
        OperationalTicket existing = byId.get(ticket.id());
        if (existing == null) {
            throw new IllegalStateException("missing ticket " + ticket.id());
        }
        if (existing.version() + 1 != ticket.version()) {
            throw new InvalidTicketTransitionException("stale ticket version on save");
        }
        byId.put(ticket.id(), ticket);
        transitions.add(transition);
    }

    @Override
    public List<OperationalTicket> listPage(String organizationId, Position after, int limit) {
        return byId.values().stream()
                .filter(ticket -> ticket.organizationId().equals(organizationId))
                .filter(ticket -> after == null || ticket.updatedAt().isBefore(after.updatedAt())
                        || (ticket.updatedAt().equals(after.updatedAt()) && ticket.id().compareTo(after.id()) > 0))
                .sorted(Comparator.comparing(OperationalTicket::updatedAt).reversed().thenComparing(OperationalTicket::id))
                .limit(limit)
                .toList();
    }

    public List<OperationalTicketTransition> transitions() {
        return List.copyOf(transitions);
    }

    private static String key(String organizationId, String value) {
        return organizationId + "|" + value;
    }
}
