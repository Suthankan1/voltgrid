package com.voltgrid.operations.application.ticket;

import com.voltgrid.operations.domain.ticket.OperationalTicket;
import com.voltgrid.operations.domain.ticket.OperationalTicketTransition;

import java.util.List;
import java.util.Optional;

public interface OperationalTicketStore {

    long nextReferenceNumber();

    Optional<OperationalTicket> findByIdempotencyKey(String organizationId, String idempotencyKey);

    Optional<OperationalTicket> findById(String organizationId, String ticketId);

    Optional<OperationalTicket> findByReference(String organizationId, String referenceCode);

    void saveNew(OperationalTicket ticket, OperationalTicketTransition createdTransition);

    void saveTransition(OperationalTicket ticket, OperationalTicketTransition transition);

    List<OperationalTicket> listByOrganization(String organizationId);
}
