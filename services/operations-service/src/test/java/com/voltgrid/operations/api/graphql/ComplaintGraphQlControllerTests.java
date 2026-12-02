package com.voltgrid.operations.api.graphql;

import com.voltgrid.operations.api.security.SecurityContext;
import com.voltgrid.operations.application.complaint.ComplaintIntakeRequest;
import com.voltgrid.operations.application.complaint.ComplaintIntakeResult;
import com.voltgrid.operations.application.complaint.ComplaintIntakeService;
import com.voltgrid.operations.application.complaint.ComplaintSlaPolicyService;
import com.voltgrid.operations.application.security.DeniedAuditClient;
import com.voltgrid.operations.domain.security.AuthenticatedUser;
import com.voltgrid.operations.domain.security.OrganizationRole;
import com.voltgrid.operations.domain.ticket.OperationalTicketStatus;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.graphql.test.autoconfigure.GraphQlTest;
import org.springframework.context.annotation.Import;
import org.springframework.graphql.test.tester.GraphQlTester;
import org.springframework.test.context.bean.override.mockito.MockitoBean;


import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@GraphQlTest(ComplaintGraphQlController.class)
@Import(OperationsGraphQlExceptionHandler.class)
class ComplaintGraphQlControllerTests {

    @Autowired
    private GraphQlTester graphQlTester;

    @MockitoBean
    private ComplaintIntakeService intakeService;

    @MockitoBean
    private ComplaintSlaPolicyService slaPolicyService;

    @MockitoBean
    private DeniedAuditClient deniedAuditClient;

    @BeforeEach
    void setUp() {
        SecurityContext.set(new AuthenticatedUser("driver-1", "d@voltgrid.lk", OrganizationRole.ORG_ADMIN, "org-a"));
        when(slaPolicyService.mode())
                .thenReturn(com.voltgrid.operations.domain.complaint.ComplaintSlaPolicyMode.DISABLED);
        when(slaPolicyService.verificationStatus())
                .thenReturn(com.voltgrid.operations.domain.complaint.ComplaintSlaPolicyVerificationStatus.UNVERIFIED_BY_COUNSEL);
        when(slaPolicyService.mayDisplaySlaTimers()).thenReturn(false);
    }

    @AfterEach
    void tearDown() {
        SecurityContext.clear();
    }

    @Test
    void shouldReportComplaintGatesDisabled() {
        graphQlTester.document("""
                query {
                  complaintSupportStatus {
                    partnerIntegrationMode
                    messagingMode
                    messagingEnabled
                    slaPolicyMode
                    slaVerificationStatus
                    slaTimersEnabled
                  }
                }
                """)
                .execute()
                .path("complaintSupportStatus.partnerIntegrationMode").entity(String.class).isEqualTo("DISABLED")
                .path("complaintSupportStatus.messagingMode").entity(String.class).isEqualTo("DISABLED")
                .path("complaintSupportStatus.messagingEnabled").entity(Boolean.class).isEqualTo(false)
                .path("complaintSupportStatus.slaPolicyMode").entity(String.class).isEqualTo("DISABLED")
                .path("complaintSupportStatus.slaVerificationStatus").entity(String.class).isEqualTo("UNVERIFIED_BY_COUNSEL")
                .path("complaintSupportStatus.slaTimersEnabled").entity(Boolean.class).isEqualTo(false);
    }

    @Test
    void shouldIntakeComplaintWithoutMessagingOrSlaTimers() {
        when(intakeService.intake(any(ComplaintIntakeRequest.class))).thenReturn(new ComplaintIntakeResult(
                "tkt_c1",
                "CMP-1001",
                OperationalTicketStatus.OPEN,
                false,
                false
        ));

        graphQlTester.document("""
                mutation {
                  intakeComplaint(input: {
                    idempotencyKey: "cmp-idem-1"
                    category: HARDWARE
                    subject: "Charger stuck"
                    details: "Cable locked"
                    stationId: "st-1"
                    interruptedCharging: true
                    attachments: [{
                      fileName: "photo.jpg"
                      contentType: "image/jpeg"
                      sizeBytes: 1200
                    }]
                  }) {
                    ticketId
                    referenceCode
                    status
                    slaTimersEnabled
                    messagingEnabled
                  }
                }
                """)
                .execute()
                .path("intakeComplaint.ticketId").entity(String.class).isEqualTo("tkt_c1")
                .path("intakeComplaint.referenceCode").entity(String.class).isEqualTo("CMP-1001")
                .path("intakeComplaint.status").entity(String.class).isEqualTo("OPEN")
                .path("intakeComplaint.slaTimersEnabled").entity(Boolean.class).isEqualTo(false)
                .path("intakeComplaint.messagingEnabled").entity(Boolean.class).isEqualTo(false);

        verify(intakeService).intake(any(ComplaintIntakeRequest.class));
    }
}
