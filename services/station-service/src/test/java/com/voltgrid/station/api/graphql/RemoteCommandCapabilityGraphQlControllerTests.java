package com.voltgrid.station.api.graphql;

import com.voltgrid.station.api.security.SecurityContext;
import com.voltgrid.station.application.command.ConnectorCommandCapabilityGate;
import com.voltgrid.station.application.command.UnsupportedStationCommandException;
import com.voltgrid.station.application.security.TenantAuthorizationService;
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

import java.util.Set;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@GraphQlTest(RemoteCommandCapabilityGraphQlController.class)
@Import(StationGraphQlExceptionHandler.class)
class RemoteCommandCapabilityGraphQlControllerTests {

    @Autowired
    private GraphQlTester graphQlTester;

    @MockitoBean
    private ConnectorCommandCapabilityGate capabilityGate;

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
    void shouldReportExtendedCommandsDisabled() {
        graphQlTester.document("""
                query {
                  remoteCommandCapabilityStatus(organizationId: "org-a") {
                    startStopCapabilityGated
                    unlockEnabled
                    resetEnabled
                    firmwareUpdateEnabled
                    commercialActivationWired
                  }
                }
                """)
                .execute()
                .path("remoteCommandCapabilityStatus.startStopCapabilityGated").entity(Boolean.class).isEqualTo(true)
                .path("remoteCommandCapabilityStatus.unlockEnabled").entity(Boolean.class).isEqualTo(false)
                .path("remoteCommandCapabilityStatus.commercialActivationWired").entity(Boolean.class).isEqualTo(false);

        verify(tenantAuthorizationService).assertAuthorized("org-a", Permission.STATION_READ);
    }

    @Test
    void shouldEvaluateStartCapabilityAllowed() {
        doNothing().when(capabilityGate).assertAllowed(
                eq("stn-1"), eq(1), eq(ConnectorCommandCapabilityGate.ACTION_REQUEST_START)
        );

        graphQlTester.document("""
                query {
                  evaluateRemoteStartCapability(organizationId: "org-a", stationId: "stn-1", evseId: 1) {
                    allowed
                    reasonCode
                    commercialActivationWired
                  }
                }
                """)
                .execute()
                .path("evaluateRemoteStartCapability.allowed").entity(Boolean.class).isEqualTo(true)
                .path("evaluateRemoteStartCapability.reasonCode").entity(String.class).isEqualTo("ALLOWED")
                .path("evaluateRemoteStartCapability.commercialActivationWired").entity(Boolean.class).isEqualTo(false);
    }

    @Test
    void shouldEvaluateStartCapabilityDenied() {
        doThrow(new UnsupportedStationCommandException("not enabled"))
                .when(capabilityGate).assertAllowed(
                        eq("stn-1"), eq(1), eq(ConnectorCommandCapabilityGate.ACTION_REQUEST_START)
                );

        graphQlTester.document("""
                query {
                  evaluateRemoteStartCapability(organizationId: "org-a", stationId: "stn-1", evseId: 1) {
                    allowed
                    reasonCode
                  }
                }
                """)
                .execute()
                .path("evaluateRemoteStartCapability.allowed").entity(Boolean.class).isEqualTo(false)
                .path("evaluateRemoteStartCapability.reasonCode").entity(String.class).isEqualTo("CAPABILITY_DENIED");
    }
}
