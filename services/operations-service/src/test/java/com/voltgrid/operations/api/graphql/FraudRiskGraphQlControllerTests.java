package com.voltgrid.operations.api.graphql;

import com.voltgrid.operations.api.security.SecurityContext;
import com.voltgrid.operations.application.fraud.FraudEvaluationRequest;
import com.voltgrid.operations.application.fraud.FraudRiskService;
import com.voltgrid.operations.application.security.DeniedAuditClient;
import com.voltgrid.operations.domain.fraud.FraudReviewDecision;
import com.voltgrid.operations.domain.fraud.FraudReviewStatus;
import com.voltgrid.operations.domain.fraud.FraudRiskFlag;
import com.voltgrid.operations.domain.fraud.FraudRiskRule;
import com.voltgrid.operations.domain.fraud.FraudSignalType;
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

@GraphQlTest(FraudRiskGraphQlController.class)
@Import(OperationsGraphQlExceptionHandler.class)
class FraudRiskGraphQlControllerTests {

    private static final Instant NOW = Instant.parse("2026-12-01T12:00:00Z");

    @Autowired
    private GraphQlTester graphQlTester;

    @MockitoBean
    private FraudRiskService fraudRiskService;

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
    void shouldReportAdverseActionsDisabled() {
        graphQlTester.document("""
                query {
                  fraudRiskStatus {
                    adverseActionMode
                    adverseActionAllowed
                    manualReviewRequired
                  }
                }
                """)
                .execute()
                .path("fraudRiskStatus.adverseActionMode").entity(String.class).isEqualTo("DISABLED")
                .path("fraudRiskStatus.adverseActionAllowed").entity(Boolean.class).isEqualTo(false)
                .path("fraudRiskStatus.manualReviewRequired").entity(Boolean.class).isEqualTo(true);
    }

    @Test
    void shouldListQueueWithoutAdverseAction() {
        when(fraudRiskService.queue(eq("org-a"), anyInt())).thenReturn(List.of(sampleFlag()));

        graphQlTester.document("""
                query {
                  fraudRiskQueue(first: 10) {
                    signalType
                    reviewStatus
                    adverseActionApplied
                  }
                }
                """)
                .execute()
                .path("fraudRiskQueue[0].signalType").entity(String.class).isEqualTo("DUPLICATE_START")
                .path("fraudRiskQueue[0].reviewStatus").entity(String.class).isEqualTo("QUEUED")
                .path("fraudRiskQueue[0].adverseActionApplied").entity(Boolean.class).isEqualTo(false);
    }

    @Test
    void shouldEvaluateSignalWithoutAdverseAction() {
        when(fraudRiskService.evaluate(any(FraudEvaluationRequest.class))).thenReturn(Optional.of(sampleFlag()));

        graphQlTester.document("""
                mutation {
                  evaluateFraudRisk(input: {
                    signalType: DUPLICATE_START
                    subjectType: "DRIVER"
                    subjectId: "drv-1"
                    operationRef: "op-1"
                    evidenceEntries: ["token=secret", "reason=retry"]
                  }) {
                    explanation
                    evidenceRedacted
                    adverseActionApplied
                  }
                }
                """)
                .execute()
                .path("evaluateFraudRisk.adverseActionApplied").entity(Boolean.class).isEqualTo(false);

        verify(fraudRiskService).evaluate(any(FraudEvaluationRequest.class));
    }

    @Test
    void shouldReviewFlagManually() {
        when(fraudRiskService.review(anyString(), anyString(), anyString(), any(), any()))
                .thenReturn(new FraudRiskFlag(
                        "frf_1", "org-a", "frr_1", FraudSignalType.DUPLICATE_START,
                        "DRIVER", "drv-1", "op-1", "cleared", "{}",
                        FraudReviewStatus.CLEARED, "op-1", FraudReviewDecision.CLEARED,
                        "ok", NOW, NOW
                ));

        graphQlTester.document("""
                mutation {
                  reviewFraudRiskFlag(input: {
                    flagId: "frf_1"
                    decision: CLEARED
                    note: "ok"
                  }) {
                    reviewStatus
                    reviewDecision
                    adverseActionApplied
                  }
                }
                """)
                .execute()
                .path("reviewFraudRiskFlag.reviewStatus").entity(String.class).isEqualTo("CLEARED")
                .path("reviewFraudRiskFlag.adverseActionApplied").entity(Boolean.class).isEqualTo(false);

        verify(fraudRiskService).review(eq("org-a"), eq("frf_1"), eq("op-1"), eq(FraudReviewDecision.CLEARED), eq("ok"));
    }

    private static FraudRiskFlag sampleFlag() {
        return new FraudRiskFlag(
                "frf_1",
                "org-a",
                "frr_1",
                FraudSignalType.DUPLICATE_START,
                "DRIVER",
                "drv-1",
                "op-1",
                "Flagged DUPLICATE_START for subject drv-1",
                "{token=[REDACTED], reason=retry}",
                FraudReviewStatus.QUEUED,
                null,
                null,
                null,
                NOW,
                null
        );
    }
}
