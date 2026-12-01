package com.voltgrid.station.api.graphql;

import com.voltgrid.station.api.security.SecurityContext;
import com.voltgrid.station.application.load.SmartChargingService;
import com.voltgrid.station.application.load.SmartChargingStore;
import com.voltgrid.station.application.security.TenantAuthorizationService;
import com.voltgrid.station.domain.load.SmartChargingSchedule;
import com.voltgrid.station.domain.load.SmartChargingScheduleStatus;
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
import java.util.Set;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@GraphQlTest(SmartChargingGraphQlController.class)
@Import(StationGraphQlExceptionHandler.class)
class SmartChargingGraphQlControllerTests {

    @Autowired
    private GraphQlTester graphQlTester;

    @MockitoBean
    private SmartChargingService smartChargingService;

    @MockitoBean
    private SmartChargingStore smartChargingStore;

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
    void shouldReportDispatchDisabled() {
        graphQlTester.document("""
                query {
                  smartChargingStatus(organizationId: "org-a") {
                    dispatchMode
                    liveProfileDispatchAllowed
                    schedulePlanningAllowed
                    readinessGuaranteeAllowed
                  }
                }
                """)
                .execute()
                .path("smartChargingStatus.dispatchMode").entity(String.class).isEqualTo("DISABLED")
                .path("smartChargingStatus.liveProfileDispatchAllowed").entity(Boolean.class).isEqualTo(false)
                .path("smartChargingStatus.readinessGuaranteeAllowed").entity(Boolean.class).isEqualTo(false);

        verify(tenantAuthorizationService).assertAuthorized("org-a", Permission.ORG_READ);
    }

    @Test
    void shouldPlanScheduleWithoutLiveDispatch() {
        when(smartChargingService.plan(
                eq("org-a"), eq("site-1"), eq("stn-1"), eq(1), eq("veh-1"),
                eq(Instant.parse("2026-12-02T10:00:00Z")), eq(10000L), eq(32), eq(16), eq(false)
        )).thenReturn(sampleSchedule());

        graphQlTester.document("""
                mutation {
                  planSmartChargingSchedule(input: {
                    organizationId: "org-a"
                    siteId: "site-1"
                    stationId: "stn-1"
                    evseId: 1
                    vehicleId: "veh-1"
                    departureAt: "2026-12-02T10:00:00Z"
                    energyNeedWh: 10000
                    siteLimitAmps: 32
                    requestedAmps: 16
                    socKnown: false
                  }) {
                    id
                    status
                    readinessGuaranteed
                  }
                }
                """)
                .execute()
                .path("planSmartChargingSchedule.id").entity(String.class).isEqualTo("scs_1")
                .path("planSmartChargingSchedule.readinessGuaranteed").entity(Boolean.class).isEqualTo(false)
                .path("planSmartChargingSchedule.status").entity(String.class).isEqualTo("FEASIBLE");

        verify(tenantAuthorizationService).assertAuthorized("org-a", Permission.ORG_MANAGE);
    }

    private static SmartChargingSchedule sampleSchedule() {
        Instant now = Instant.parse("2026-12-01T10:00:00Z");
        return new SmartChargingSchedule(
                "scs_1", "org-a", "site-1", "stn-1", 1, "veh-1",
                Instant.parse("2026-12-02T10:00:00Z"), 10000L, 32, 16,
                SmartChargingScheduleStatus.FEASIBLE,
                "Schedule feasible under amp/time estimate; SoC unknown so readiness not guaranteed",
                false, 1, now, now
        );
    }
}
