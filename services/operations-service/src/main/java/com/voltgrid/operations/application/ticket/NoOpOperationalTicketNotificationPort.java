package com.voltgrid.operations.application.ticket;

import com.voltgrid.operations.domain.ticket.OperationalTicket;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Component
@Profile("notification-sandbox & !prod & !production")
public class NoOpOperationalTicketNotificationPort implements OperationalTicketNotificationPort {

    @Override
    public void onTicketCreated(OperationalTicket ticket) {
        // OPS-03 notifications remain disabled in this foundation.
    }

    @Override
    public void onTicketTransitioned(OperationalTicket ticket, String fromStatus, String toStatus) {
        // Escalation paging stays external / disabled.
    }
}
