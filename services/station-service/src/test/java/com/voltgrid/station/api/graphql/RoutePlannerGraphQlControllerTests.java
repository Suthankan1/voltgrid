package com.voltgrid.station.api.graphql;

import com.voltgrid.station.api.security.SecurityContext;
import com.voltgrid.station.application.routing.RoutePlannerService;
import com.voltgrid.station.application.routing.RoutePlannerStore;
import com.voltgrid.station.application.security.TenantAuthorizationService;
import com.voltgrid.station.domain.routing.RoutePlanRequest;
import com.voltgrid.station.domain.routing.RoutePlanStatus;
import com.voltgrid.station.domain.routing.RoutePlanStop;
import com.voltgrid.station.domain.routing.RouteStopFreshness;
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

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@GraphQlTest(RoutePlannerGraphQlController.class)
@Import(StationGraphQlExceptionHandler.class)
class RoutePlannerGraphQlControllerTests {

    @Autowired
    private GraphQlTester graphQlTester;

    @MockitoBean
    private RoutePlannerService routePlannerService;

    @MockitoBean
    private RoutePlannerStore routePlannerStore;

    @MockitoBean
    private TenantAuthorizationService tenantAuthorizationService;

    @BeforeEach
    void setUp() {
        when(tenantAuthorizationService.resolveAuthorizedOrganizationId(any())).thenReturn("org-a");
        SecurityContext.set(new AuthenticatedUser("drv-1", "drv@voltgrid.lk", Set.of("DRIVER"), "org-a"));
        when(routePlannerService.mayClaimGuaranteedArrivalSoc(any())).thenReturn(false);
        when(routePlannerService.mayClaimGuaranteedChargerAvailability(any())).thenReturn(false);
    }

    @AfterEach
    void tearDown() {
        SecurityContext.clear();
    }

    @Test
    void shouldReportProviderDisabled() {
        graphQlTester.document("""
                query {
                  routePlannerStatus(organizationId: "org-a") {
                    licensedRoutingProviderMode
                    liveProviderAllowed
                    syntheticPlansAllowed
                    arrivalSocGuaranteed
                    chargerAvailabilityGuaranteed
                  }
                }
                """)
                .execute()
                .path("routePlannerStatus.licensedRoutingProviderMode").entity(String.class).isEqualTo("DISABLED")
                .path("routePlannerStatus.liveProviderAllowed").entity(Boolean.class).isEqualTo(false)
                .path("routePlannerStatus.arrivalSocGuaranteed").entity(Boolean.class).isEqualTo(false);

        verify(tenantAuthorizationService).assertAuthorized("org-a", Permission.SESSION_READ);
    }

    @Test
    void shouldPlanSyntheticRouteWithoutGuarantees() {
        RoutePlanRequest plan = samplePlan();
        when(routePlannerService.plan(
                eq("org-a"), eq("drv-1"),
                eq(new BigDecimal("6.900000")), eq(new BigDecimal("79.850000")),
                eq(new BigDecimal("7.000000")), eq(new BigDecimal("79.900000")),
                eq("veh-1"), eq("CCS2"),
                eq(true), eq(true), eq(true),
                eq(RouteStopFreshness.FRESH)
        )).thenReturn(plan);

        graphQlTester.document("""
                mutation {
                  planRoute(input: {
                    organizationId: "org-a"
                    originLat: "6.900000"
                    originLon: "79.850000"
                    destLat: "7.000000"
                    destLon: "79.900000"
                    vehicleId: "veh-1"
                    connectorType: "CCS2"
                    locationConsent: true
                    connectorCompatible: true
                    coverageAvailable: true
                    candidateFreshness: FRESH
                  }) {
                    id
                    status
                    arrivalSocGuaranteed
                    chargerAvailabilityGuaranteed
                    stops { stationId freshnessStatus }
                  }
                }
                """)
                .execute()
                .path("planRoute.id").entity(String.class).isEqualTo("rplan_1")
                .path("planRoute.status").entity(String.class).isEqualTo("PLANNED_SYNTHETIC")
                .path("planRoute.arrivalSocGuaranteed").entity(Boolean.class).isEqualTo(false)
                .path("planRoute.chargerAvailabilityGuaranteed").entity(Boolean.class).isEqualTo(false);

        verify(tenantAuthorizationService).assertAuthorized("org-a", Permission.DRIVER_COMMAND);
    }

    @Test
    void shouldLoadOwnedPlanOnly() {
        when(routePlannerStore.findById("rplan_1")).thenReturn(Optional.of(samplePlan()));

        graphQlTester.document("""
                query {
                  routePlan(organizationId: "org-a", planId: "rplan_1") {
                    id
                    arrivalSocGuaranteed
                  }
                }
                """)
                .execute()
                .path("routePlan.id").entity(String.class).isEqualTo("rplan_1")
                .path("routePlan.arrivalSocGuaranteed").entity(Boolean.class).isEqualTo(false);
    }

    @Test
    void routePlanHidesForeignTenantAndSubject() {
        when(routePlannerStore.findById("rplan_1")).thenReturn(Optional.of(samplePlan()));
        when(tenantAuthorizationService.resolveAuthorizedOrganizationId("org-b")).thenReturn("org-b");

        graphQlTester.document("""
                { routePlan(organizationId: "org-b", planId: "rplan_1") { id } }
                """).execute().path("routePlan").valueIsNull();

        SecurityContext.set(new AuthenticatedUser("drv-2", "other@example.test", Set.of(), "org-a"));
        graphQlTester.document("""
                { routePlan(organizationId: "org-a", planId: "rplan_1") { id } }
                """).execute().path("routePlan").valueIsNull();
    }

    private static RoutePlanRequest samplePlan() {
        Instant now = Instant.parse("2026-12-01T10:00:00Z");
        return new RoutePlanRequest(
                "rplan_1", "org-a", "drv-1",
                new BigDecimal("6.900000"), new BigDecimal("79.850000"),
                new BigDecimal("7.000000"), new BigDecimal("79.900000"),
                "veh-1", "CCS2", true,
                RoutePlanStatus.PLANNED_SYNTHETIC,
                "Synthetic plan while licensed provider DISABLED",
                List.of(new RoutePlanStop(
                        "rstop_1", 0, "SYNTHETIC_MIDPOINT",
                        new BigDecimal("6.950000"), new BigDecimal("79.875000"),
                        RouteStopFreshness.FRESH, null
                )),
                now
        );
    }
}
