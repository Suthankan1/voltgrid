package com.voltgrid.station.api.graphql;

import com.voltgrid.station.application.fleet.FleetFinanceDisabledException;
import com.voltgrid.station.application.fleet.FleetPortalService;
import com.voltgrid.station.application.security.TenantAuthorizationService;
import com.voltgrid.station.domain.fleet.Fleet;
import com.voltgrid.station.domain.fleet.FleetFinanceViewMode;
import com.voltgrid.station.domain.fleet.FleetStatus;
import com.voltgrid.station.domain.fleet.VehicleReadinessFreshness;
import com.voltgrid.station.domain.fleet.VehicleReadinessSnapshot;
import com.voltgrid.station.domain.security.Permission;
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
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@GraphQlTest(FleetPortalGraphQlController.class)
@Import(StationGraphQlExceptionHandler.class)
class FleetPortalGraphQlControllerTests {

    @Autowired
    private GraphQlTester graphQlTester;

    @MockitoBean
    private FleetPortalService fleetPortalService;

    @MockitoBean
    private TenantAuthorizationService tenantAuthorizationService;

    @BeforeEach
    void setUp() {
        when(tenantAuthorizationService.resolveAuthorizedOrganizationId(any())).thenReturn("org-1");
    }

    @Test
    void shouldReportFinanceDisabled() {
        graphQlTester.document("""
                query {
                  fleetPortalStatus(organizationId: "org-1") {
                    financeViewMode
                    financeViewsEnabled
                    readinessClaimAllowed
                  }
                }
                """)
                .execute()
                .path("fleetPortalStatus.financeViewMode").entity(String.class).isEqualTo("DISABLED")
                .path("fleetPortalStatus.financeViewsEnabled").entity(Boolean.class).isEqualTo(false)
                .path("fleetPortalStatus.readinessClaimAllowed").entity(Boolean.class).isEqualTo(false);

        verify(tenantAuthorizationService).assertAuthorized("org-1", Permission.ORG_READ);
    }

    @Test
    void shouldListFleets() {
        Instant now = Instant.parse("2026-12-01T12:00:00Z");
        when(fleetPortalService.listFleets("org-1")).thenReturn(List.of(
                new Fleet("flt_1", "org-1", "Depot A", FleetStatus.ACTIVE, now, now)
        ));

        graphQlTester.document("""
                query {
                  fleets(organizationId: "org-1") {
                    id
                    name
                    status
                  }
                }
                """)
                .execute()
                .path("fleets[0].id").entity(String.class).isEqualTo("flt_1")
                .path("fleets[0].name").entity(String.class).isEqualTo("Depot A");
    }

    @Test
    void shouldNotClaimReadinessWhenMissing() {
        when(fleetPortalService.readiness(eq("org-1"), eq("flt_1"), eq("veh_1"), any()))
                .thenReturn(new VehicleReadinessSnapshot(
                        "flt_1", "veh_1", VehicleReadinessFreshness.MISSING, null, null,
                        "No telemetry; readiness not claimed"
                ));

        graphQlTester.document("""
                query {
                  fleetVehicleReadiness(input: {
                    organizationId: "org-1"
                    fleetId: "flt_1"
                    vehicleId: "veh_1"
                  }) {
                    freshness
                    stateOfChargePercent
                    readinessClaimAllowed
                  }
                }
                """)
                .execute()
                .path("fleetVehicleReadiness.freshness").entity(String.class).isEqualTo("MISSING")
                .path("fleetVehicleReadiness.readinessClaimAllowed").entity(Boolean.class).isEqualTo(false);
    }

    @Test
    void shouldFailClosedOnFinanceView() {
        doThrow(new FleetFinanceDisabledException(FleetFinanceViewMode.DISABLED))
                .when(fleetPortalService).financeView("org-1", "flt_1");

        graphQlTester.document("""
                query {
                  fleetFinanceView(organizationId: "org-1", fleetId: "flt_1") {
                    mode
                    enabled
                  }
                }
                """)
                .execute()
                .errors()
                .satisfy(errors -> {
                    org.assertj.core.api.Assertions.assertThat(errors).hasSize(1);
                    org.assertj.core.api.Assertions.assertThat(errors.get(0).getExtensions())
                            .containsEntry("code", "FLEET_FINANCE_DISABLED");
                });
    }

    @Test
    void shouldCreateFleet() {
        Instant now = Instant.parse("2026-12-01T12:00:00Z");
        when(fleetPortalService.createFleet("org-1", "Depot B"))
                .thenReturn(new Fleet("flt_2", "org-1", "Depot B", FleetStatus.ACTIVE, now, now));

        graphQlTester.document("""
                mutation {
                  createFleet(input: { organizationId: "org-1", name: "Depot B" }) {
                    id
                    name
                    status
                  }
                }
                """)
                .execute()
                .path("createFleet.name").entity(String.class).isEqualTo("Depot B");

        verify(tenantAuthorizationService).assertAuthorized("org-1", Permission.ORG_MANAGE);
    }
}
