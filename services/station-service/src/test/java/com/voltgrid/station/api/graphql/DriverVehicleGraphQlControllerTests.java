package com.voltgrid.station.api.graphql;

import com.voltgrid.station.api.security.SecurityContext;
import com.voltgrid.station.application.security.TenantAuthorizationService;
import com.voltgrid.station.application.vehicle.DriverVehicleService;
import com.voltgrid.station.application.vehicle.EvseCompatibilityService;
import com.voltgrid.station.application.vehicle.VehicleAccessDeniedException;
import com.voltgrid.station.domain.evse.ConnectorCapability;
import com.voltgrid.station.domain.evse.ConnectorPowerType;
import com.voltgrid.station.domain.security.AuthenticatedUser;
import com.voltgrid.station.domain.security.Permission;
import com.voltgrid.station.domain.vehicle.CompatibilityDecision;
import com.voltgrid.station.domain.vehicle.DriverVehicle;
import com.voltgrid.station.domain.vehicle.DriverVehicleStatus;
import com.voltgrid.station.domain.vehicle.VehicleAttributeSource;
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
import java.util.Set;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@GraphQlTest(DriverVehicleGraphQlController.class)
@Import(StationGraphQlExceptionHandler.class)
class DriverVehicleGraphQlControllerTests {

    @Autowired
    private GraphQlTester graphQlTester;

    @MockitoBean
    private DriverVehicleService driverVehicleService;

    @MockitoBean
    private EvseCompatibilityService compatibilityService;

    @MockitoBean
    private TenantAuthorizationService tenantAuthorizationService;

    @BeforeEach
    void setUp() {
        when(tenantAuthorizationService.resolveAuthorizedOrganizationId(any())).thenReturn("org-1");
        SecurityContext.set(new AuthenticatedUser("drv-1", "drv@voltgrid.lk", Set.of("DRIVER"), "org-1"));
    }

    @AfterEach
    void tearDown() {
        SecurityContext.clear();
    }

    @Test
    void shouldReportUnverifiedCatalogueOnly() {
        graphQlTester.document("""
                query {
                  vehicleCatalogueStatus(organizationId: "org-1") {
                    catalogueMode
                    verifiedCataloguePromotionEnabled
                    chargeCurveClaimAllowed
                    arrivalRangeClaimAllowed
                  }
                }
                """)
                .execute()
                .path("vehicleCatalogueStatus.catalogueMode").entity(String.class).isEqualTo("UNVERIFIED_ONLY")
                .path("vehicleCatalogueStatus.verifiedCataloguePromotionEnabled").entity(Boolean.class).isEqualTo(false)
                .path("vehicleCatalogueStatus.chargeCurveClaimAllowed").entity(Boolean.class).isEqualTo(false);

        verify(tenantAuthorizationService).assertAuthorized("org-1", Permission.DRIVER_COMMAND);
    }

    @Test
    void shouldCreateUserDeclaredVehicle() {
        when(driverVehicleService.createUserDeclared(
                eq("org-1"), eq("drv-1"), eq("My Leaf"), eq("CCS2"), eq(ConnectorPowerType.DC), eq(true)
        )).thenReturn(sampleVehicle());

        graphQlTester.document("""
                mutation {
                  createDriverVehicle(input: {
                    organizationId: "org-1"
                    displayName: "My Leaf"
                    connectorStandard: "CCS2"
                    powerType: "DC"
                    makeDefault: true
                  }) {
                    id
                    displayName
                    attributeSource
                    isDefault
                  }
                }
                """)
                .execute()
                .path("createDriverVehicle.displayName").entity(String.class).isEqualTo("My Leaf")
                .path("createDriverVehicle.attributeSource").entity(String.class).isEqualTo("USER_DECLARED")
                .path("createDriverVehicle.isDefault").entity(Boolean.class).isEqualTo(true);
    }

    @Test
    void shouldReturnUnknownCompatibilityWhenMetadataMissing() {
        when(driverVehicleService.getOwnedActive("veh_1", "org-1", "drv-1")).thenReturn(sampleVehicle());
        when(compatibilityService.evaluate(any(DriverVehicle.class), any(ConnectorCapability.class)))
                .thenReturn(CompatibilityDecision.UNKNOWN);

        graphQlTester.document("""
                query {
                  evaluateEvseCompatibility(input: {
                    organizationId: "org-1"
                    vehicleId: "veh_1"
                  }) {
                    decision
                    chargeCurveClaimAllowed
                    arrivalRangeClaimAllowed
                  }
                }
                """)
                .execute()
                .path("evaluateEvseCompatibility.decision").entity(String.class).isEqualTo("UNKNOWN")
                .path("evaluateEvseCompatibility.chargeCurveClaimAllowed").entity(Boolean.class).isEqualTo(false)
                .path("evaluateEvseCompatibility.arrivalRangeClaimAllowed").entity(Boolean.class).isEqualTo(false);
    }

    @Test
    void shouldDenyForeignVehicle() {
        when(driverVehicleService.getOwnedActive("veh_x", "org-1", "drv-1"))
                .thenThrow(new VehicleAccessDeniedException("Vehicle not owned by driver or not active"));

        graphQlTester.document("""
                query {
                  evaluateEvseCompatibility(input: {
                    organizationId: "org-1"
                    vehicleId: "veh_x"
                    evseConnectorStandard: "CCS2"
                    evsePowerType: "DC"
                  }) {
                    decision
                  }
                }
                """)
                .execute()
                .errors()
                .satisfy(errors -> {
                    org.assertj.core.api.Assertions.assertThat(errors).hasSize(1);
                    org.assertj.core.api.Assertions.assertThat(errors.get(0).getExtensions())
                            .containsEntry("code", "VEHICLE_ACCESS_DENIED");
                });
    }

    @Test
    void shouldListActiveVehicles() {
        when(driverVehicleService.listActive("org-1", "drv-1")).thenReturn(List.of(sampleVehicle()));

        graphQlTester.document("""
                query {
                  driverVehicles(organizationId: "org-1") {
                    id
                    displayName
                    status
                  }
                }
                """)
                .execute()
                .path("driverVehicles[0].id").entity(String.class).isEqualTo("veh_1")
                .path("driverVehicles[0].status").entity(String.class).isEqualTo("ACTIVE");
    }

    private static DriverVehicle sampleVehicle() {
        Instant now = Instant.parse("2026-12-01T12:00:00Z");
        return new DriverVehicle(
                "veh_1",
                "org-1",
                "drv-1",
                "My Leaf",
                "CCS2",
                ConnectorPowerType.DC,
                null,
                VehicleAttributeSource.USER_DECLARED,
                true,
                DriverVehicleStatus.ACTIVE,
                now,
                now,
                null
        );
    }
}
