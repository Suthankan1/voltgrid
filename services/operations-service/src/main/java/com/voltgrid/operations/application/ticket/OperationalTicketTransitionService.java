package com.voltgrid.operations.application.ticket;

import com.voltgrid.operations.domain.ticket.OperationalTicket;
import com.voltgrid.operations.domain.ticket.OperationalTicketStatus;
import com.voltgrid.operations.domain.ticket.OperationalTicketTransition;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Instant;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * Guarded ticket lifecycle transitions (OPS-02). Concurrent updates use optimistic version checks in the store.
 */
@Service
public class OperationalTicketTransitionService {

    private final OperationalTicketStore store;
    private final @Nullable OperationalTicketNotificationPort notifications;
    private final Clock clock;

    public OperationalTicketTransitionService(
            OperationalTicketStore store,
            @Nullable OperationalTicketNotificationPort notifications,
            Clock clock
    ) {
        this.store = store;
        this.notifications = notifications;
        this.clock = clock;
    }

    public OperationalTicket assign(
            String organizationId,
            String ticketId,
            String actorSubjectId,
            String assigneeSubjectId,
            String note,
            long expectedVersion
    ) {
        requireNonBlank(assigneeSubjectId, "assigneeSubjectId");
        return transition(
                organizationId,
                ticketId,
                actorSubjectId,
                OperationalTicketStatus.ASSIGNED,
                assigneeSubjectId.trim(),
                note,
                expectedVersion
        );
    }

    public OperationalTicket resolve(
            String organizationId,
            String ticketId,
            String actorSubjectId,
            String note,
            long expectedVersion
    ) {
        return transition(
                organizationId,
                ticketId,
                actorSubjectId,
                OperationalTicketStatus.RESOLVED,
                null,
                note,
                expectedVersion
        );
    }

    public OperationalTicket close(
            String organizationId,
            String ticketId,
            String actorSubjectId,
            String note,
            long expectedVersion
    ) {
        return transition(
                organizationId,
                ticketId,
                actorSubjectId,
                OperationalTicketStatus.CLOSED,
                null,
                note,
                expectedVersion
        );
    }

    public OperationalTicket reopen(
            String organizationId,
            String ticketId,
            String actorSubjectId,
            String note,
            long expectedVersion
    ) {
        return transition(
                organizationId,
                ticketId,
                actorSubjectId,
                OperationalTicketStatus.OPEN,
                null,
                note,
                expectedVersion
        );
    }

    private OperationalTicket transition(
            String organizationId,
            String ticketId,
            String actorSubjectId,
            OperationalTicketStatus toStatus,
            String assigneeOverride,
            String note,
            long expectedVersion
    ) {
        requireNonBlank(organizationId, "organizationId");
        requireNonBlank(ticketId, "ticketId");
        requireNonBlank(actorSubjectId, "actorSubjectId");
        Objects.requireNonNull(toStatus, "toStatus");

        OperationalTicket current = store.findById(organizationId, ticketId)
                .orElseThrow(() -> new TicketAccessDeniedException("ticket not found for tenant"));
        if (current.version() != expectedVersion) {
            throw new InvalidTicketTransitionException(
                    "concurrent update detected; expected version=" + expectedVersion
                            + " actual=" + current.version()
            );
        }
        if (!isAllowed(current.status(), toStatus)) {
            throw new InvalidTicketTransitionException(
                    "invalid transition " + current.status() + " -> " + toStatus
            );
        }

        Instant now = clock.instant();
        Instant resolvedAt = toStatus == OperationalTicketStatus.RESOLVED
                ? now
                : (toStatus == OperationalTicketStatus.OPEN ? null : current.resolvedAt());
        Instant closedAt = toStatus == OperationalTicketStatus.CLOSED
                ? now
                : (toStatus == OperationalTicketStatus.OPEN || toStatus == OperationalTicketStatus.ASSIGNED
                ? null
                : current.closedAt());
        String assignee = toStatus == OperationalTicketStatus.ASSIGNED
                ? assigneeOverride
                : (toStatus == OperationalTicketStatus.OPEN ? null : current.assigneeSubjectId());

        OperationalTicket updated = current.withTransition(toStatus, assignee, now, resolvedAt, closedAt);
        OperationalTicketTransition transition = new OperationalTicketTransition(
                "trn_" + UUID.randomUUID().toString().replace("-", ""),
                updated.id(),
                updated.organizationId(),
                current.status(),
                toStatus,
                actorSubjectId.trim(),
                note,
                now
        );
        store.saveTransition(updated, transition);
        if (notifications != null) {
            notifications.onTicketTransitioned(updated, current.status().name(), toStatus.name());
        }
        return updated;
    }

    static boolean isAllowed(OperationalTicketStatus from, OperationalTicketStatus to) {
        if (from == to) {
            return false;
        }
        return switch (from) {
            case OPEN -> Set.of(
                    OperationalTicketStatus.ASSIGNED,
                    OperationalTicketStatus.RESOLVED,
                    OperationalTicketStatus.CLOSED
            ).contains(to);
            case ASSIGNED -> Set.of(
                    OperationalTicketStatus.RESOLVED,
                    OperationalTicketStatus.CLOSED,
                    OperationalTicketStatus.OPEN
            ).contains(to);
            case RESOLVED -> Set.of(
                    OperationalTicketStatus.CLOSED,
                    OperationalTicketStatus.OPEN
            ).contains(to);
            case CLOSED -> to == OperationalTicketStatus.OPEN;
        };
    }

    private static void requireNonBlank(String value, String name) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(name + " is required");
        }
    }
}
