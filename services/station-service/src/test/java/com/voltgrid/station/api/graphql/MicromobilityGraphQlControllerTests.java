package com.voltgrid.station.api.graphql;

import com.voltgrid.station.api.security.SecurityContext;
import com.voltgrid.station.application.micromobility.MicromobilityService;
import com.voltgrid.station.application.micromobility.MicromobilityStore;
import com.voltgrid.station.application.security.TenantAuthorizationService;
import com.voltgrid.station.domain.micromobility.MicromobilityCompatibility;
import com.voltgrid.station.domain.micromobility.MicromobilityEvseCapability;
import com.voltgrid.station.domain.micromobility.MicromobilityVehicleClass;
import com.voltgrid.station.domain.micromobility.MicromobilityVehicleProfile;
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
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@GraphQlTest(MicromobilityGraphQlController.class)
@Import(StationGraphQlExceptionHandler.class)
class MicromobilityGraphQlControllerTests {

    @Autowired
    private GraphQlTester graphQlTester;

    @MockitoBean
    private MicromobilityService micromobilityService;

    @MockitoBean
    private MicromobilityStore micromobilityStore;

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
    void shouldReportBatterySwapDisabled() {
        graphQlTester.document("""
                query {
                  micromobilityStatus(organizationId: "org-a") {
                    batterySwapMode
                    batterySwapAllowed
                    profileRegistrationAllowed
                  }
                }
                """)
                .execute()
                .path("micromobilityStatus.batterySwapMode").entity(String.class).isEqualTo("DISABLED")
                .path("micromobilityStatus.batterySwapAllowed").entity(Boolean.class).isEqualTo(false);

        verify(tenantAuthorizationService).assertAuthorized("org-a", Permission.ORG_READ);
    }

    @Test
    void shouldRegisterProfileWithoutBatterySwap() {
        when(micromobilityService.registerProfile(
                eq("org-a"), eq("drv-1"), eq(MicromobilityVehicleClass.TWO_WHEELER),
                eq("TYPE2"), eq(3000L), eq(16)
        )).thenReturn(sampleProfile());

        graphQlTester.document("""
                mutation {
                  registerMicromobilityVehicleProfile(input: {
                    organizationId: "org-a"
                    driverSubjectId: "drv-1"
                    vehicleClass: TWO_WHEELER
                    connectorType: "TYPE2"
                    batteryCapacityWh: 3000
                    maxChargeAmps: 16
                  }) {
                    id
                    vehicleClass
                    status
                  }
                }
                """)
                .execute()
                .path("registerMicromobilityVehicleProfile.id").entity(String.class).isEqualTo("mmv_1")
                .path("registerMicromobilityVehicleProfile.vehicleClass").entity(String.class).isEqualTo("TWO_WHEELER");

        verify(tenantAuthorizationService).assertAuthorized("org-a", Permission.ORG_MANAGE);
    }

    @Test
    void shouldEvaluateCompatibilityWithoutSwapClaim() {
        when(micromobilityStore.findProfile("mmv_1")).thenReturn(Optional.of(sampleProfile()));
        when(micromobilityService.evaluate(any(), eq("stn-1"), eq(1)))
                .thenReturn(MicromobilityCompatibility.COMPATIBLE);

        graphQlTester.document("""
                query {
                  micromobilityCompatibility(
                    organizationId: "org-a"
                    profileId: "mmv_1"
                    stationId: "stn-1"
                    evseId: 1
                  ) {
                    result
                    batterySwapClaimed
                  }
                }
                """)
                .execute()
                .path("micromobilityCompatibility.result").entity(String.class).isEqualTo("COMPATIBLE")
                .path("micromobilityCompatibility.batterySwapClaimed").entity(Boolean.class).isEqualTo(false);
    }

    private static MicromobilityVehicleProfile sampleProfile() {
        Instant now = Instant.parse("2026-12-01T10:00:00Z");
        return new MicromobilityVehicleProfile(
                "mmv_1", "org-a", "drv-1", MicromobilityVehicleClass.TWO_WHEELER,
                "TYPE2", 3000L, 16, "ACTIVE", now, now
        );
    }
}
