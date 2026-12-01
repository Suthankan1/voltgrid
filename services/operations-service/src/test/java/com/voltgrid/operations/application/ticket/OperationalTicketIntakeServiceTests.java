package com.voltgrid.operations.application.ticket;

import com.voltgrid.operations.domain.ticket.OperationalTicket;
import com.voltgrid.operations.domain.ticket.OperationalTicketSeverity;
import com.voltgrid.operations.domain.ticket.OperationalTicketSource;
import com.voltgrid.operations.domain.ticket.OperationalTicketStatus;
import com.voltgrid.operations.domain.ticket.PartnerIntegrationMode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class OperationalTicketIntakeServiceTests {

    private static final Instant NOW = Instant.parse("2026-12-01T06:00:00Z");

    private InMemoryOperationalTicketStore store;
    private OperationalTicketIntakeService service;

    @BeforeEach
    void setUp() {
        store = new InMemoryOperationalTicketStore();
        service = new OperationalTicketIntakeService(
                store,
                new NoOpOperationalTicketNotificationPort(),
                Clock.fixed(NOW, ZoneOffset.UTC)
        );
    }

    @Test
    void partnerIntegrationRemainsDisabled() {
        assertThat(service.partnerIntegrationMode()).isEqualTo(PartnerIntegrationMode.DISABLED);
    }

    @Test
    void intakesComplaintWithReferenceOwnerStatusTimestamps() {
        OperationalTicket ticket = service.intake(complaint("org-1", "idem-1", null));

        assertThat(ticket.referenceCode()).startsWith("VG-T-");
        assertThat(ticket.status()).isEqualTo(OperationalTicketStatus.OPEN);
        assertThat(ticket.ownerSubjectId()).isEqualTo("owner-1");
        assertThat(ticket.createdAt()).isEqualTo(NOW);
        assertThat(ticket.source()).isEqualTo(OperationalTicketSource.CUSTOMER_COMPLAINT);
        assertThat(ticket.stationId()).isNull();
    }

    @Test
    void idempotentReplayReturnsSameTicket() {
        OperationalTicket first = service.intake(complaint("org-1", "idem-dup", "STATION-1"));
        OperationalTicket second = service.intake(complaint("org-1", "idem-dup", "STATION-1"));

        assertThat(second.id()).isEqualTo(first.id());
        assertThat(store.listByOrganization("org-1")).hasSize(1);
    }

    @Test
    void rejectsOfflineOnlyFaultInference() {
        assertThatThrownBy(() -> service.intake(new OperationalTicketIntakeRequest(
                "org-1",
                OperationalTicketSource.OPERATOR_REPORT,
                OperationalTicketSeverity.HIGH,
                "STATION-1",
                null,
                null,
                "Station offline",
                "auto from offline",
                "owner-1",
                "idem-offline",
                true
        ))).isInstanceOf(InvalidTicketTransitionException.class)
                .hasMessageContaining("offline");
    }

    @Test
    void rejectsObservabilityAutoIntake() {
        assertThatThrownBy(() -> service.intake(new OperationalTicketIntakeRequest(
                "org-1",
                OperationalTicketSource.OBSERVABILITY_ALERT,
                OperationalTicketSeverity.CRITICAL,
                "STATION-1",
                null,
                null,
                "ServiceDown",
                null,
                "owner-1",
                "idem-alert",
                false
        ))).isInstanceOf(InvalidTicketTransitionException.class)
                .hasMessageContaining("observability");
    }

    @Test
    void requireOwnedDeniesCrossTenant() {
        OperationalTicket ticket = service.intake(complaint("org-1", "idem-x", "STATION-1"));

        assertThatThrownBy(() -> service.requireOwned("org-1", ticket.id(), "org-2"))
                .isInstanceOf(TicketAccessDeniedException.class);
        assertThat(service.requireOwned("org-1", ticket.id(), "org-1").id()).isEqualTo(ticket.id());
    }

    private static OperationalTicketIntakeRequest complaint(String org, String idem, String stationId) {
        return new OperationalTicketIntakeRequest(
                org,
                OperationalTicketSource.CUSTOMER_COMPLAINT,
                OperationalTicketSeverity.MEDIUM,
                stationId,
                null,
                null,
                "Charger issue",
                "details",
                "owner-1",
                idem,
                false
        );
    }
}
