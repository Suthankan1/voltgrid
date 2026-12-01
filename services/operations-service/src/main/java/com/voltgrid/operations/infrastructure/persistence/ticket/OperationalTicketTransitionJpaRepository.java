package com.voltgrid.operations.infrastructure.persistence.ticket;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface OperationalTicketTransitionJpaRepository
        extends JpaRepository<OperationalTicketTransitionEntity, String> {

    List<OperationalTicketTransitionEntity> findByTicketIdOrderByCreatedAtAsc(String ticketId);
}
