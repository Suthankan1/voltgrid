package com.voltgrid.operations.api.graphql;

import com.voltgrid.operations.api.security.SecurityContext;
import com.voltgrid.operations.application.complaint.ComplaintIntakeRequest;
import com.voltgrid.operations.application.complaint.ComplaintIntakeResult;
import com.voltgrid.operations.application.complaint.ComplaintIntakeService;
import com.voltgrid.operations.application.ticket.OperationalTicketStore;
import com.voltgrid.operations.domain.complaint.ComplaintCategory;
import com.voltgrid.operations.domain.security.AuthenticatedUser;
import com.voltgrid.operations.domain.security.OrganizationRole;
import com.voltgrid.operations.domain.ticket.OperationalTicket;
import com.voltgrid.operations.domain.ticket.OperationalTicketSeverity;
import com.voltgrid.operations.domain.ticket.OperationalTicketSource;
import com.voltgrid.operations.domain.ticket.OperationalTicketStatus;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class DriverComplaintGraphQlControllerTests {
    private static final String SUBMISSION_ID = UUID.randomUUID().toString();
    private static final String REFERENCE = "VG-T-ORGA-000012";
    private final ComplaintIntakeService intake = mock();
    private final OperationalTicketStore tickets = mock();
    private final DriverComplaintGraphQlController controller = new DriverComplaintGraphQlController(intake, tickets);

    @AfterEach
    void clearAuthentication() {
        SecurityContext.clear();
    }

    @Test
    void submissionUsesSignedTenantAndActorAndSeparatesIdenticalKeysAcrossActors() {
        when(intake.intake(any())).thenReturn(new ComplaintIntakeResult(
                "ticket", REFERENCE, OperationalTicketStatus.OPEN, false, false));
        when(tickets.findById("org-a", "ticket")).thenReturn(
                Optional.of(ticket("driver-a", OperationalTicketSource.CUSTOMER_COMPLAINT)),
                Optional.of(ticket("driver-b", OperationalTicketSource.CUSTOMER_COMPLAINT)));
        authenticate("org-a", "driver-a");
        assertThat(controller.driverIntakeComplaint(input()).referenceCode()).isEqualTo(REFERENCE);
        authenticate("org-a", "driver-b");
        assertThat(controller.driverIntakeComplaint(input()).referenceCode()).isEqualTo(REFERENCE);

        var request = ArgumentCaptor.forClass(ComplaintIntakeRequest.class);
        verify(intake, times(2)).intake(request.capture());
        var first = request.getAllValues().getFirst();
        var second = request.getAllValues().getLast();
        assertThat(first.organizationId()).isEqualTo("org-a");
        assertThat(first.ownerSubjectId()).isEqualTo("driver-a");
        assertThat(first.stationId()).isNull();
        assertThat(first.locale()).isEqualTo("ta");
        assertThat(second.ownerSubjectId()).isEqualTo("driver-b");
        assertThat(first.idempotencyKey()).isNotEqualTo(second.idempotencyKey());
    }

    @Test
    void concurrentReplayReturnsTheExistingOwnedComplaint() {
        authenticate("org-a", "driver-a");
        when(intake.intake(any())).thenThrow(new IllegalStateException("duplicate",
                new DataIntegrityViolationException("unique key")));
        when(tickets.findByIdempotencyKey(eq("org-a"), anyString()))
                .thenReturn(Optional.of(ticket("driver-a", OperationalTicketSource.CUSTOMER_COMPLAINT)));

        assertThat(controller.driverIntakeComplaint(input()).referenceCode()).isEqualTo(REFERENCE);
    }

    @Test
    void lookupAllowsOnlyOwnedComplaintsInTheActiveOrganization() {
        when(tickets.findByReference("org-a", REFERENCE))
                .thenReturn(Optional.of(ticket("driver-a", OperationalTicketSource.CUSTOMER_COMPLAINT)),
                        Optional.of(ticket("driver-a", OperationalTicketSource.OPERATOR_REPORT)),
                        Optional.of(ticket("driver-a", OperationalTicketSource.CUSTOMER_COMPLAINT)));

        authenticate("org-a", "driver-a");
        assertThat(controller.driverComplaintStatus(REFERENCE).status()).isEqualTo(OperationalTicketStatus.OPEN);
        assertThat(controller.driverComplaintStatus(REFERENCE)).isNull();
        authenticate("org-a", "driver-b");
        assertThat(controller.driverComplaintStatus(REFERENCE)).isNull();
        authenticate("org-b", "driver-a");
        assertThat(controller.driverComplaintStatus(REFERENCE)).isNull();
        verify(tickets).findByReference("org-b", REFERENCE);
    }

    @Test
    void anonymousAndInvalidSubmissionsStopBeforeTicketAccess() {
        assertThatThrownBy(() -> controller.driverIntakeComplaint(input()))
                .isInstanceOf(ResponseStatusException.class);
        assertThatThrownBy(() -> controller.driverComplaintStatus(REFERENCE))
                .isInstanceOf(ResponseStatusException.class);
        authenticate("org-a", "driver-a");
        assertThatThrownBy(() -> controller.driverIntakeComplaint(
                new DriverComplaintGraphQlController.DriverIntakeComplaintInput(
                        SUBMISSION_ID, ComplaintCategory.HARDWARE, "Charger", " ", "ta")))
                .isInstanceOf(IllegalArgumentException.class);
        verifyNoInteractions(intake, tickets);
    }

    private static void authenticate(String organization, String subject) {
        SecurityContext.set(new AuthenticatedUser(subject, "fixture@example.test", OrganizationRole.TECHNICIAN, organization));
    }

    private static DriverComplaintGraphQlController.DriverIntakeComplaintInput input() {
        return new DriverComplaintGraphQlController.DriverIntakeComplaintInput(
                SUBMISSION_ID, ComplaintCategory.HARDWARE, "Charger", "Cable stuck", "ta");
    }

    private static OperationalTicket ticket(String owner, OperationalTicketSource source) {
        var now = Instant.EPOCH;
        return new OperationalTicket("ticket", "org-a", REFERENCE, source, OperationalTicketSeverity.MEDIUM,
                OperationalTicketStatus.OPEN, null, null, null, "Charger", "Cable stuck", owner, null,
                "fixture", 0, now, now, null, null);
    }
}
