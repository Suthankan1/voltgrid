package com.voltgrid.operations.api.graphql;

import com.voltgrid.operations.api.security.SecurityContext;
import com.voltgrid.operations.application.security.DeniedAuditClient;
import com.voltgrid.operations.application.ticket.InvalidTicketTransitionException;
import com.voltgrid.operations.application.ticket.OperationalTicketIntakeRequest;
import com.voltgrid.operations.application.ticket.OperationalTicketIntakeService;
import com.voltgrid.operations.application.ticket.OperationalTicketStore;
import com.voltgrid.operations.application.ticket.OperationalTicketTransitionService;
import com.voltgrid.operations.domain.security.AuthenticatedUser;
import com.voltgrid.operations.domain.security.OrganizationRole;
import com.voltgrid.operations.domain.ticket.OperationalTicket;
import com.voltgrid.operations.domain.ticket.OperationalTicketSeverity;
import com.voltgrid.operations.domain.ticket.OperationalTicketSource;
import com.voltgrid.operations.domain.ticket.OperationalTicketStatus;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.graphql.test.autoconfigure.GraphQlTest;
import org.springframework.context.annotation.Import;
import org.springframework.graphql.test.tester.GraphQlTester;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.time.Instant;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@GraphQlTest(OperationalTicketGraphQlController.class)
@Import(OperationsGraphQlExceptionHandler.class)
class OperationalTicketGraphQlControllerTests {

    @Autowired
    private GraphQlTester graphQlTester;

    @MockitoBean
    private OperationalTicketIntakeService intakeService;

    @MockitoBean
    private OperationalTicketTransitionService transitionService;

    @MockitoBean
    private OperationalTicketStore ticketStore;

    @MockitoBean
    private DeniedAuditClient deniedAuditClient;

    @BeforeEach
    void setUp() {
        SecurityContext.set(new AuthenticatedUser("op-1", "op@voltgrid.lk", OrganizationRole.ORG_ADMIN, "org-a"));
        when(intakeService.partnerIntegrationMode())
                .thenReturn(com.voltgrid.operations.domain.ticket.PartnerIntegrationMode.DISABLED);
    }

    @AfterEach
    void tearDown() {
        SecurityContext.clear();
    }

    @Test
    void shouldReportPartnerBridgeDisabled() {
        graphQlTester.document("""
                query {
                  operationalTicketPartnerMode {
                    partnerIntegrationMode
                    partnerBridgeEnabled
                    observabilityAutoIntakeEnabled
                  }
                }
                """)
                .execute()
                .path("operationalTicketPartnerMode.partnerIntegrationMode")
                .entity(String.class).isEqualTo("DISABLED")
                .path("operationalTicketPartnerMode.partnerBridgeEnabled")
                .entity(Boolean.class).isEqualTo(false)
                .path("operationalTicketPartnerMode.observabilityAutoIntakeEnabled")
                .entity(Boolean.class).isEqualTo(false);
    }

    @Test
    void shouldListTenantTickets() {
        when(ticketStore.listByOrganization("org-a")).thenReturn(List.of(sampleTicket()));

        graphQlTester.document("""
                query {
                  operationalTickets {
                    id
                    referenceCode
                    status
                    partnerIntegrationMode
                  }
                }
                """)
                .execute()
                .path("operationalTickets[0].id").entity(String.class).isEqualTo("tkt_1")
                .path("operationalTickets[0].status").entity(String.class).isEqualTo("OPEN")
                .path("operationalTickets[0].partnerIntegrationMode").entity(String.class).isEqualTo("DISABLED");
    }

    @Test
    void shouldIntakeComplaintWithoutOfflineInference() {
        when(intakeService.intake(any(OperationalTicketIntakeRequest.class))).thenReturn(sampleTicket());

        graphQlTester.document("""
                mutation {
                  intakeOperationalTicket(input: {
                    source: CUSTOMER_COMPLAINT
                    severity: MEDIUM
                    subject: "Charger fault"
                    idempotencyKey: "idem-1"
                    inferFaultFromOfflineOnly: false
                  }) {
                    id
                    referenceCode
                    status
                    partnerIntegrationMode
                  }
                }
                """)
                .execute()
                .path("intakeOperationalTicket.id").entity(String.class).isEqualTo("tkt_1")
                .path("intakeOperationalTicket.partnerIntegrationMode").entity(String.class).isEqualTo("DISABLED");

        verify(intakeService).intake(any(OperationalTicketIntakeRequest.class));
    }

    @Test
    void shouldRejectOfflineOnlyInferenceViaService() {
        when(intakeService.intake(any(OperationalTicketIntakeRequest.class)))
                .thenThrow(new InvalidTicketTransitionException(
                        "must not create tickets by inferring fault solely from offline status"
                ));

        graphQlTester.document("""
                mutation {
                  intakeOperationalTicket(input: {
                    source: OPERATOR_REPORT
                    severity: HIGH
                    subject: "Station offline"
                    idempotencyKey: "idem-offline"
                    inferFaultFromOfflineOnly: true
                  }) {
                    id
                  }
                }
                """)
                .execute()
                .errors()
                .satisfy(errors -> {
                    org.assertj.core.api.Assertions.assertThat(errors).hasSize(1);
                    org.assertj.core.api.Assertions.assertThat(errors.get(0).getExtensions())
                            .containsEntry("code", "INVALID_TICKET_TRANSITION");
                });
    }

    @Test
    void shouldAssignWithOptimisticVersion() {
        when(transitionService.assign(eq("org-a"), eq("tkt_1"), eq("op-1"), eq("assignee-1"), eq("take"), eq(0L)))
                .thenReturn(sampleTicket().withTransition(
                        OperationalTicketStatus.ASSIGNED,
                        "assignee-1",
                        Instant.parse("2026-12-01T12:01:00Z"),
                        null,
                        null
                ));

        graphQlTester.document("""
                mutation {
                  assignOperationalTicket(input: {
                    ticketId: "tkt_1"
                    assigneeSubjectId: "assignee-1"
                    note: "take"
                    expectedVersion: 0
                  }) {
                    id
                    status
                    assigneeSubjectId
                    version
                  }
                }
                """)
                .execute()
                .path("assignOperationalTicket.status").entity(String.class).isEqualTo("ASSIGNED")
                .path("assignOperationalTicket.assigneeSubjectId").entity(String.class).isEqualTo("assignee-1")
                .path("assignOperationalTicket.version").entity(Integer.class).isEqualTo(1);
    }

    private static OperationalTicket sampleTicket() {
        Instant now = Instant.parse("2026-12-01T12:00:00Z");
        return new OperationalTicket(
                "tkt_1",
                "org-a",
                "VG-T-ORG-A-000001",
                OperationalTicketSource.CUSTOMER_COMPLAINT,
                OperationalTicketSeverity.MEDIUM,
                OperationalTicketStatus.OPEN,
                null,
                null,
                null,
                "Charger fault",
                "details",
                "op-1",
                null,
                "idem-1",
                0L,
                now,
                now,
                null,
                null
        );
    }
}
