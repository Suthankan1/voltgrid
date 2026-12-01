package com.voltgrid.operations.application.ticket;

import com.voltgrid.operations.domain.ticket.OperationalTicket;
import com.voltgrid.operations.domain.ticket.OperationalTicketSeverity;
import com.voltgrid.operations.domain.ticket.OperationalTicketSource;
import com.voltgrid.operations.domain.ticket.OperationalTicketStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class OperationalTicketTransitionServiceTests {

    private static final Instant NOW = Instant.parse("2026-12-01T06:05:00Z");

    private InMemoryOperationalTicketStore store;
    private OperationalTicketIntakeService intake;
    private OperationalTicketTransitionService transitions;

    @BeforeEach
    void setUp() {
        store = new InMemoryOperationalTicketStore();
        Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);
        NoOpOperationalTicketNotificationPort notifications = new NoOpOperationalTicketNotificationPort();
        intake = new OperationalTicketIntakeService(store, notifications, clock);
        transitions = new OperationalTicketTransitionService(store, notifications, clock);
    }

    @Test
    void assignResolveCloseAndReopenFollowGuardedLifecycle() {
        OperationalTicket open = intake.intake(request("idem-lifecycle"));

        OperationalTicket assigned = transitions.assign(
                "org-1", open.id(), "actor-1", "tech-1", "assign", open.version()
        );
        assertThat(assigned.status()).isEqualTo(OperationalTicketStatus.ASSIGNED);
        assertThat(assigned.assigneeSubjectId()).isEqualTo("tech-1");
        assertThat(assigned.version()).isEqualTo(1);

        OperationalTicket resolved = transitions.resolve(
                "org-1", assigned.id(), "tech-1", "fixed", assigned.version()
        );
        assertThat(resolved.status()).isEqualTo(OperationalTicketStatus.RESOLVED);
        assertThat(resolved.resolvedAt()).isEqualTo(NOW);

        OperationalTicket closed = transitions.close(
                "org-1", resolved.id(), "owner-1", "done", resolved.version()
        );
        assertThat(closed.status()).isEqualTo(OperationalTicketStatus.CLOSED);
        assertThat(closed.closedAt()).isEqualTo(NOW);

        OperationalTicket reopened = transitions.reopen(
                "org-1", closed.id(), "owner-1", "regressed", closed.version()
        );
        assertThat(reopened.status()).isEqualTo(OperationalTicketStatus.OPEN);
        assertThat(reopened.assigneeSubjectId()).isNull();
        assertThat(reopened.closedAt()).isNull();
    }

    @Test
    void rejectsInvalidTransitionAndStaleVersion() {
        OperationalTicket open = intake.intake(request("idem-bad"));

        assertThatThrownBy(() -> transitions.reopen(
                "org-1", open.id(), "actor-1", "noop", open.version()
        )).isInstanceOf(InvalidTicketTransitionException.class)
                .hasMessageContaining("invalid transition");

        transitions.assign("org-1", open.id(), "actor-1", "tech-1", "ok", open.version());
        assertThatThrownBy(() -> transitions.assign(
                "org-1", open.id(), "actor-1", "tech-2", "stale", open.version()
        )).isInstanceOf(InvalidTicketTransitionException.class)
                .hasMessageContaining("concurrent update");
    }

    @Test
    void transitionAllowedMatrixMatchesVg207StyleRecovery() {
        assertThat(OperationalTicketTransitionService.isAllowed(
                OperationalTicketStatus.OPEN, OperationalTicketStatus.ASSIGNED
        )).isTrue();
        assertThat(OperationalTicketTransitionService.isAllowed(
                OperationalTicketStatus.CLOSED, OperationalTicketStatus.OPEN
        )).isTrue();
        assertThat(OperationalTicketTransitionService.isAllowed(
                OperationalTicketStatus.CLOSED, OperationalTicketStatus.ASSIGNED
        )).isFalse();
    }

    private static OperationalTicketIntakeRequest request(String idem) {
        return new OperationalTicketIntakeRequest(
                "org-1",
                OperationalTicketSource.OPERATOR_REPORT,
                OperationalTicketSeverity.HIGH,
                "STATION-1",
                "txn-1",
                "1:1",
                "Connector faulted",
                "observed Faulted status",
                "owner-1",
                idem,
                false
        );
    }
}
