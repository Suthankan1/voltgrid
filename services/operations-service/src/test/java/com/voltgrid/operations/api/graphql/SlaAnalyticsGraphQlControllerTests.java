package com.voltgrid.operations.api.graphql;

import com.voltgrid.operations.api.security.SecurityContext;
import com.voltgrid.operations.application.security.DeniedAuditClient;
import com.voltgrid.operations.application.sla.SlaAnalyticsService;
import com.voltgrid.operations.application.sla.SlaAnalyticsStore;
import com.voltgrid.operations.domain.security.AuthenticatedUser;
import com.voltgrid.operations.domain.security.OrganizationRole;
import com.voltgrid.operations.domain.sla.SlaMetricSnapshot;
import com.voltgrid.operations.domain.sla.SlaMetricType;
import com.voltgrid.operations.domain.sla.SlaObservationWindow;
import com.voltgrid.operations.domain.sla.SlaScopeType;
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
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@GraphQlTest(SlaAnalyticsGraphQlController.class)
@Import(OperationsGraphQlExceptionHandler.class)
class SlaAnalyticsGraphQlControllerTests {

    private static final Instant NOW = Instant.parse("2026-12-01T12:00:00Z");

    @Autowired
    private GraphQlTester graphQlTester;

    @MockitoBean
    private SlaAnalyticsService slaAnalyticsService;

    @MockitoBean
    private SlaAnalyticsStore slaAnalyticsStore;

    @MockitoBean
    private DeniedAuditClient deniedAuditClient;

    @BeforeEach
    void setUp() {
        SecurityContext.set(new AuthenticatedUser("op-1", "op@voltgrid.lk", OrganizationRole.ORG_ADMIN, "org-a"));
        when(slaAnalyticsService.mayPublishPublicUptimeClaim(any())).thenReturn(false);
    }

    @AfterEach
    void tearDown() {
        SecurityContext.clear();
    }

    @Test
    void shouldReportPublicUptimeClaimsDisabled() {
        graphQlTester.document("""
                query {
                  slaAnalyticsStatus {
                    publicUptimeClaimMode
                    publicUptimeClaimAllowed
                    zeroDenominatorCountsAsPerfect
                  }
                }
                """)
                .execute()
                .path("slaAnalyticsStatus.publicUptimeClaimMode").entity(String.class).isEqualTo("DISABLED")
                .path("slaAnalyticsStatus.publicUptimeClaimAllowed").entity(Boolean.class).isEqualTo(false)
                .path("slaAnalyticsStatus.zeroDenominatorCountsAsPerfect").entity(Boolean.class).isEqualTo(false);
    }

    @Test
    void shouldListMetricsWithoutPublicClaim() {
        when(slaAnalyticsStore.listMetrics("org-a")).thenReturn(List.of(sampleMetric(0, true, null)));

        graphQlTester.document("""
                query {
                  slaMetrics {
                    metricType
                    insufficientData
                    publicUptimeClaimAllowed
                    ratioBps
                  }
                }
                """)
                .execute()
                .path("slaMetrics[0].metricType").entity(String.class).isEqualTo("AVAILABILITY")
                .path("slaMetrics[0].insufficientData").entity(Boolean.class).isEqualTo(true)
                .path("slaMetrics[0].publicUptimeClaimAllowed").entity(Boolean.class).isEqualTo(false);
    }

    @Test
    void shouldOpenObservationWindow() {
        when(slaAnalyticsService.openWindow(anyString(), any(), any(), any(), any(), anyString()))
                .thenReturn(sampleWindow());

        graphQlTester.document("""
                mutation {
                  openSlaObservationWindow(input: {
                    scopeType: TENANT
                    windowStart: "2026-12-01T00:00:00Z"
                    windowEnd: "2026-12-02T00:00:00Z"
                    timezone: "Asia/Colombo"
                  }) {
                    id
                    scopeType
                    timezone
                  }
                }
                """)
                .execute()
                .path("openSlaObservationWindow.id").entity(String.class).isEqualTo("slaw_1")
                .path("openSlaObservationWindow.scopeType").entity(String.class).isEqualTo("TENANT");

        verify(slaAnalyticsService).openWindow(
                eq("org-a"),
                eq(SlaScopeType.TENANT),
                eq(null),
                eq(Instant.parse("2026-12-01T00:00:00Z")),
                eq(Instant.parse("2026-12-02T00:00:00Z")),
                eq("Asia/Colombo")
        );
    }

    @Test
    void shouldComputeRatioWithZeroDenominatorInsufficient() {
        when(slaAnalyticsStore.findWindow("slaw_1")).thenReturn(Optional.of(sampleWindow()));
        when(slaAnalyticsService.computeRatioMetric(anyString(), any(), anyLong(), anyLong(), anyString()))
                .thenReturn(sampleMetric(0, true, null));

        graphQlTester.document("""
                mutation {
                  computeSlaRatioMetric(input: {
                    windowId: "slaw_1"
                    metricType: AVAILABILITY
                    numerator: 0
                    denominator: 0
                    provenance: "pilot-fixture"
                  }) {
                    insufficientData
                    ratioBps
                    publicUptimeClaimAllowed
                  }
                }
                """)
                .execute()
                .path("computeSlaRatioMetric.insufficientData").entity(Boolean.class).isEqualTo(true)
                .path("computeSlaRatioMetric.publicUptimeClaimAllowed").entity(Boolean.class).isEqualTo(false);

        verify(slaAnalyticsService).computeRatioMetric(
                eq("slaw_1"),
                eq(SlaMetricType.AVAILABILITY),
                eq(0L),
                eq(0L),
                eq("pilot-fixture")
        );
    }

    private static SlaObservationWindow sampleWindow() {
        return new SlaObservationWindow(
                "slaw_1",
                "org-a",
                SlaScopeType.TENANT,
                null,
                Instant.parse("2026-12-01T00:00:00Z"),
                Instant.parse("2026-12-02T00:00:00Z"),
                "Asia/Colombo",
                NOW
        );
    }

    private static SlaMetricSnapshot sampleMetric(long denominator, boolean insufficient, Integer ratioBps) {
        return new SlaMetricSnapshot(
                "slam_1",
                "org-a",
                "slaw_1",
                SlaMetricType.AVAILABILITY,
                0,
                denominator,
                ratioBps,
                (int) Math.min(Integer.MAX_VALUE, denominator),
                insufficient,
                "pilot-fixture",
                NOW
        );
    }
}
