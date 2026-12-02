package com.voltgrid.operations.api.graphql;

import com.voltgrid.operations.api.security.SecurityContext;
import com.voltgrid.operations.application.maintenance.AnomalyAlertStore;
import com.voltgrid.operations.application.maintenance.PredictiveMaintenanceService;
import com.voltgrid.operations.application.security.DeniedAuditClient;
import com.voltgrid.operations.domain.maintenance.AnomalyAlertMode;
import com.voltgrid.operations.domain.maintenance.AnomalyReviewStatus;
import com.voltgrid.operations.domain.maintenance.AnomalySeverity;
import com.voltgrid.operations.domain.maintenance.MaintenanceAnomalyAlert;
import com.voltgrid.operations.domain.security.AuthenticatedUser;
import com.voltgrid.operations.domain.security.OrganizationRole;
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
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@GraphQlTest(PredictiveMaintenanceGraphQlController.class)
@Import(OperationsGraphQlExceptionHandler.class)
class PredictiveMaintenanceGraphQlControllerTests {

    private static final Instant NOW = Instant.parse("2026-12-01T12:00:00Z");

    @Autowired
    private GraphQlTester graphQlTester;

    @MockitoBean
    private PredictiveMaintenanceService predictiveMaintenanceService;

    @MockitoBean
    private AnomalyAlertStore anomalyAlertStore;

    @MockitoBean
    private DeniedAuditClient deniedAuditClient;

    @BeforeEach
    void setUp() {
        SecurityContext.set(new AuthenticatedUser("op-1", "op@voltgrid.lk", OrganizationRole.ORG_ADMIN, "org-a"));
    }

    @AfterEach
    void tearDown() {
        SecurityContext.clear();
    }

    @Test
    void shouldReportAutomatedShutdownDisabled() {
        graphQlTester.document("""
                query {
                  predictiveMaintenanceStatus {
                    automatedShutdownMode
                    automatedShutdownAllowed
                    alertMode
                  }
                }
                """)
                .execute()
                .path("predictiveMaintenanceStatus.automatedShutdownMode").entity(String.class).isEqualTo("DISABLED")
                .path("predictiveMaintenanceStatus.automatedShutdownAllowed").entity(Boolean.class).isEqualTo(false)
                .path("predictiveMaintenanceStatus.alertMode").entity(String.class).isEqualTo("SHADOW");
    }

    @Test
    void shouldListShadowAlertsWithoutShutdownClaim() {
        when(anomalyAlertStore.listByOrganization("org-a")).thenReturn(List.of(sampleAlert()));

        graphQlTester.document("""
                query {
                  maintenanceAnomalyAlerts {
                    ruleCode
                    mode
                    automatedShutdownAllowed
                  }
                }
                """)
                .execute()
                .path("maintenanceAnomalyAlerts[0].ruleCode").entity(String.class).isEqualTo("STALE_TELEMETRY_BURST")
                .path("maintenanceAnomalyAlerts[0].mode").entity(String.class).isEqualTo("SHADOW")
                .path("maintenanceAnomalyAlerts[0].automatedShutdownAllowed").entity(Boolean.class).isEqualTo(false);
    }

    @Test
    void shouldEvaluateStaleTelemetryShadowAlert() {
        when(predictiveMaintenanceService.evaluateStaleTelemetry(anyString(), anyString(), any(), anyInt()))
                .thenReturn(Optional.of(sampleAlert()));

        graphQlTester.document("""
                mutation {
                  evaluateStaleTelemetryAnomaly(input: {
                    stationId: "st-1"
                    consecutiveStaleSamples: 5
                  }) {
                    mode
                    automatedShutdownAllowed
                    severity
                  }
                }
                """)
                .execute()
                .path("evaluateStaleTelemetryAnomaly.mode").entity(String.class).isEqualTo("SHADOW")
                .path("evaluateStaleTelemetryAnomaly.automatedShutdownAllowed").entity(Boolean.class).isEqualTo(false);

        verify(predictiveMaintenanceService).evaluateStaleTelemetry(eq("org-a"), eq("st-1"), eq(null), eq(5));
    }

    @Test
    void shouldReviewAlertWithoutEnablingShutdown() {
        when(anomalyAlertStore.findById("maa_1")).thenReturn(Optional.of(sampleAlert()));
        when(predictiveMaintenanceService.review(eq("maa_1"), eq(AnomalyReviewStatus.CONFIRMED)))
                .thenReturn(new MaintenanceAnomalyAlert(
                        "maa_1", "org-a", "st-1", null,
                        PredictiveMaintenanceService.RULE_STALE_TELEMETRY,
                        AnomalySeverity.MEDIUM,
                        "reviewed",
                        5,
                        AnomalyAlertMode.SHADOW,
                        AnomalyReviewStatus.CONFIRMED,
                        NOW,
                        NOW
                ));

        graphQlTester.document("""
                mutation {
                  reviewMaintenanceAnomalyAlert(input: {
                    alertId: "maa_1"
                    reviewStatus: CONFIRMED
                  }) {
                    reviewStatus
                    automatedShutdownAllowed
                  }
                }
                """)
                .execute()
                .path("reviewMaintenanceAnomalyAlert.reviewStatus").entity(String.class).isEqualTo("CONFIRMED")
                .path("reviewMaintenanceAnomalyAlert.automatedShutdownAllowed").entity(Boolean.class).isEqualTo(false);

        verify(predictiveMaintenanceService).review("maa_1", AnomalyReviewStatus.CONFIRMED);
    }

    private static MaintenanceAnomalyAlert sampleAlert() {
        return new MaintenanceAnomalyAlert(
                "maa_1",
                "org-a",
                "st-1",
                null,
                PredictiveMaintenanceService.RULE_STALE_TELEMETRY,
                AnomalySeverity.MEDIUM,
                "consecutiveStaleSamples=5; shadow only; human review required",
                5,
                AnomalyAlertMode.SHADOW,
                AnomalyReviewStatus.PENDING,
                NOW,
                null
        );
    }
}
