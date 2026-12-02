package com.voltgrid.station.api.graphql;

import com.voltgrid.station.api.security.SecurityContext;
import com.voltgrid.station.application.load.V2gService;
import com.voltgrid.station.application.load.V2gStore;
import com.voltgrid.station.application.security.TenantAuthorizationService;
import com.voltgrid.station.domain.load.V2gProgramEnrollment;
import com.voltgrid.station.domain.load.V2gProgramStatus;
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

@GraphQlTest(V2gGraphQlController.class)
@Import(StationGraphQlExceptionHandler.class)
class V2gGraphQlControllerTests {

    @Autowired
    private GraphQlTester graphQlTester;

    @MockitoBean
    private V2gService v2gService;

    @MockitoBean
    private V2gStore v2gStore;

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
    void shouldReportGridExportDisabled() {
        graphQlTester.document("""
                query {
                  v2gStatus(organizationId: "org-a") {
                    activationMode
                    gridExportAllowed
                    bidirectionalDispatchAllowed
                    optInRecordingAllowed
                  }
                }
                """)
                .execute()
                .path("v2gStatus.activationMode").entity(String.class).isEqualTo("DISABLED")
                .path("v2gStatus.gridExportAllowed").entity(Boolean.class).isEqualTo(false)
                .path("v2gStatus.bidirectionalDispatchAllowed").entity(Boolean.class).isEqualTo(false);

        verify(tenantAuthorizationService).assertAuthorized("org-a", Permission.ORG_READ);
    }

    @Test
    void shouldEnrollWithoutAuthorizingExport() {
        when(v2gService.enroll(
                eq("org-a"), eq("site-1"), eq("stn-1"), eq(1), eq("veh-1"), eq("UTILITY-1"),
                eq(true), eq(true), eq(true), eq(true), eq(5000), eq(2000)
        )).thenReturn(sampleEnrollment());

        graphQlTester.document("""
                mutation {
                  enrollV2gProgram(input: {
                    organizationId: "org-a"
                    siteId: "site-1"
                    stationId: "stn-1"
                    evseId: 1
                    vehicleId: "veh-1"
                    utilityProgramId: "UTILITY-1"
                    vehicleCompatible: true
                    evseCompatible: true
                    protocolSupportsBidirectional: true
                    driverOptIn: true
                    exportLimitWatts: 5000
                    requestedExportWatts: 2000
                  }) {
                    id
                    status
                    gridExportAuthorized
                  }
                }
                """)
                .execute()
                .path("enrollV2gProgram.id").entity(String.class).isEqualTo("v2g_1")
                .path("enrollV2gProgram.gridExportAuthorized").entity(Boolean.class).isEqualTo(false)
                .path("enrollV2gProgram.status").entity(String.class).isEqualTo("OPT_IN_RECORDED");

        verify(tenantAuthorizationService).assertAuthorized("org-a", Permission.ORG_MANAGE);
    }

    private static V2gProgramEnrollment sampleEnrollment() {
        Instant now = Instant.parse("2026-12-01T10:00:00Z");
        return new V2gProgramEnrollment(
                "v2g_1", "org-a", "site-1", "stn-1", 1, "veh-1", "UTILITY-1",
                true, true, true, true, 5000, 2000,
                V2gProgramStatus.OPT_IN_RECORDED, false,
                "Opt-in and compatibility recorded under export limit; V2G activation DISABLED pending utility/OEM validation",
                1, now, now
        );
    }
}
