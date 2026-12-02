package com.voltgrid.station.api.graphql;

import com.voltgrid.station.api.security.SecurityContext;
import com.voltgrid.station.application.load.SolarBessService;
import com.voltgrid.station.application.load.SolarBessStore;
import com.voltgrid.station.application.security.TenantAuthorizationService;
import com.voltgrid.station.domain.load.SiteSolarBessSnapshot;
import com.voltgrid.station.domain.load.SolarBessOptimizationPlan;
import com.voltgrid.station.domain.load.SolarBessPlanStatus;
import com.voltgrid.station.domain.load.TelemetryFreshness;
import com.voltgrid.station.domain.security.AuthenticatedUser;
import com.voltgrid.station.domain.security.Permission;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.graphql.test.autoconfigure.GraphQlTest;
import org.springframework.context.annotation.Import;
import org.springframework.graphql.test.tester.GraphQlTester;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.time.Instant;
import java.util.Optional;
import java.util.Set;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@GraphQlTest(SolarBessGraphQlController.class)
@Import(StationGraphQlExceptionHandler.class)
class SolarBessGraphQlControllerTests {

    @Autowired
    private GraphQlTester graphQlTester;

    @MockitoBean
    private SolarBessService solarBessService;

    @MockitoBean
    private SolarBessStore solarBessStore;

    @MockitoBean
    private TenantAuthorizationService tenantAuthorizationService;

    @BeforeEach
    void setUp() {
        when(tenantAuthorizationService.resolveAuthorizedOrganizationId(any())).thenReturn("org-a");
        SecurityContext.set(new AuthenticatedUser("ops-1", "ops@voltgrid.lk", Set.of("ORG_ADMIN"), "org-a"));
    }

    @AfterEach
    void tearDown() {
        SecurityContext.clear();
    }

    @Test
    void shouldReportLiveDispatchDisabled() {
        graphQlTester.document("""
                query {
                  solarBessStatus(organizationId: "org-a") {
                    dispatchMode
                    liveInverterDispatchAllowed
                    shadowPlanningAllowed
                  }
                }
                """)
                .execute()
                .path("solarBessStatus.dispatchMode").entity(String.class).isEqualTo("DISABLED")
                .path("solarBessStatus.liveInverterDispatchAllowed").entity(Boolean.class).isEqualTo(false);

        verify(tenantAuthorizationService).assertAuthorized("org-a", Permission.ORG_READ);
    }

    @Test
    void shouldPlanShadowWithoutLiveDispatch() {
        when(solarBessStore.findSnapshot("sns_1")).thenReturn(Optional.of(sampleSnapshot()));
        when(solarBessService.plan(eq("sns_1"), eq(-2000), eq(5000))).thenReturn(samplePlan());

        graphQlTester.document("""
                mutation {
                  planSolarBessOptimization(input: {
                    organizationId: "org-a"
                    snapshotId: "sns_1"
                    desiredBatteryPowerWatts: -2000
                    siteDemandWatts: 5000
                  }) {
                    id
                    status
                    liveDispatchAuthorized
                  }
                }
                """)
                .execute()
                .path("planSolarBessOptimization.id").entity(String.class).isEqualTo("sbp_1")
                .path("planSolarBessOptimization.liveDispatchAuthorized").entity(Boolean.class).isEqualTo(false)
                .path("planSolarBessOptimization.status").entity(String.class).isEqualTo("OPTIMIZED_SHADOW");

        verify(tenantAuthorizationService).assertAuthorized("org-a", Permission.ORG_MANAGE);
    }

    private static SiteSolarBessSnapshot sampleSnapshot() {
        Instant now = Instant.parse("2026-12-01T10:00:00Z");
        return new SiteSolarBessSnapshot(
                "sns_1", "org-a", "site-1", now,
                1000L, 3000L, -500L, 55, 10, 90,
                5000, 5000, 8000,
                TelemetryFreshness.FRESH, TelemetryFreshness.FRESH, TelemetryFreshness.FRESH,
                false, "Verified meter/PV/BESS state; shadow planning allowed; live dispatch still DISABLED",
                now
        );
    }

    private static SolarBessOptimizationPlan samplePlan() {
        Instant now = Instant.parse("2026-12-01T10:00:00Z");
        return new SolarBessOptimizationPlan(
                "sbp_1", "org-a", "site-1", "sns_1",
                SolarBessPlanStatus.OPTIMIZED_SHADOW, -2000, 2000,
                true, true, true, false,
                "Shadow optimized under inverter/grid constraints",
                1, now, now
        );
    }
}
