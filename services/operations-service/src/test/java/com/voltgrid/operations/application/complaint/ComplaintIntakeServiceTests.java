package com.voltgrid.operations.application.complaint;

import com.voltgrid.operations.application.ticket.InMemoryOperationalTicketStore;
import com.voltgrid.operations.application.ticket.NoOpOperationalTicketNotificationPort;
import com.voltgrid.operations.application.ticket.OperationalTicketIntakeService;
import com.voltgrid.operations.domain.complaint.ComplaintAttachmentDescriptor;
import com.voltgrid.operations.domain.complaint.ComplaintCategory;
import com.voltgrid.operations.domain.ticket.OperationalTicketStatus;
import com.voltgrid.operations.domain.ticket.PartnerIntegrationMode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ComplaintIntakeServiceTests {

    private ComplaintIntakeService service;
    private InMemoryOperationalTicketStore store;

    @BeforeEach
    void setUp() {
        store = new InMemoryOperationalTicketStore();
        OperationalTicketIntakeService ticketIntake = new OperationalTicketIntakeService(
                store,
                new NoOpOperationalTicketNotificationPort(),
                Clock.fixed(Instant.parse("2026-12-01T06:30:00Z"), ZoneOffset.UTC)
        );
        service = new ComplaintIntakeService(
                ticketIntake,
                new ComplaintAttachmentPolicy(),
                new ComplaintSlaPolicyService(),
                new NoOpComplaintMessagingPort()
        );
    }

    @Test
    void intakesComplaintWithTicketReferenceAndGatesDisabled() {
        ComplaintIntakeResult result = service.intake(new ComplaintIntakeRequest(
                "org-1",
                "driver-1",
                "idem-complaint-1",
                ComplaintCategory.SESSION,
                "Interrupted charge",
                "stopped unexpectedly",
                "STATION-1",
                "txn-1",
                "STATION-1:txn-1",
                "en",
                true,
                List.of(new ComplaintAttachmentDescriptor("note.txt", "text/plain", 12))
        ));

        assertThat(result.referenceCode()).startsWith("VG-T-");
        assertThat(result.status()).isEqualTo(OperationalTicketStatus.OPEN);
        assertThat(result.slaTimersEnabled()).isFalse();
        assertThat(result.messagingEnabled()).isFalse();
        assertThat(service.partnerIntegrationMode()).isEqualTo(PartnerIntegrationMode.DISABLED);
        assertThat(store.listByOrganization("org-1")).hasSize(1);
        assertThat(store.listByOrganization("org-1").getFirst().details())
                .contains("interruptedCharging=true")
                .contains("category=SESSION");
    }

    @Test
    void rejectsUnsafeAttachmentBeforeTicketCreate() {
        assertThatThrownBy(() -> service.intake(new ComplaintIntakeRequest(
                "org-1",
                "driver-1",
                "idem-bad-attach",
                ComplaintCategory.OTHER,
                "Help",
                "details",
                null,
                null,
                null,
                "ta",
                false,
                List.of(new ComplaintAttachmentDescriptor("x.exe", "application/pdf", 10))
        ))).isInstanceOf(IllegalArgumentException.class);
        assertThat(store.listByOrganization("org-1")).isEmpty();
    }
}
