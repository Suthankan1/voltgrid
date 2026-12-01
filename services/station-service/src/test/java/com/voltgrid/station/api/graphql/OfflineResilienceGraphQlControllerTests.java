package com.voltgrid.station.api.graphql;

import com.voltgrid.station.api.security.SecurityContext;
import com.voltgrid.station.application.resilience.OfflineResiliencePolicyService;
import com.voltgrid.station.application.security.TenantAuthorizationService;
import com.voltgrid.station.domain.CommandStatus;
import com.voltgrid.station.domain.resilience.DisconnectBillingPosture;
import com.voltgrid.station.domain.resilience.OfflineDisconnectDisposition;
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
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@GraphQlTest(OfflineResilienceGraphQlController.class)
@Import(StationGraphQlExceptionHandler.class)
class OfflineResilienceGraphQlControllerTests {

    @Autowired
    private GraphQlTester graphQlTester;

    @MockitoBean
    private OfflineResiliencePolicyService offlineResiliencePolicyService;

    @MockitoBean
    private TenantAuthorizationService tenantAuthorizationService;

    @BeforeEach
    void setUp() {
        when(tenantAuthorizationService.resolveAuthorizedOrganizationId(any())).thenReturn("org-a");
        SecurityContext.set(new AuthenticatedUser("ops-1", "ops@voltgrid.lk", Set.of("ORG_ADMIN"), "org-a"));
        when(offlineResiliencePolicyService.mayOfferUniversalOfflineStart()).thenReturn(false);
        when(offlineResiliencePolicyService.mayDispatchRemoteCommandWhileStationOffline()).thenReturn(false);
        when(offlineResiliencePolicyService.mayAuthorizeLocallyOffline()).thenReturn(false);
    }

    @AfterEach
    void tearDown() {
        SecurityContext.clear();
    }

    @Test
    void shouldReportOfflineCapabilityDisabled() {
        graphQlTester.document("""
                query {
                  offlineResilienceStatus(organizationId: "org-a") {
                    chargerOfflineCapabilityMode
                    liveHardwareDispatchMode
                    universalOfflineStartAllowed
                    remoteCommandWhileOfflineAllowed
                    localOfflineAuthorizationAllowed
                  }
                }
                """)
                .execute()
                .path("offlineResilienceStatus.chargerOfflineCapabilityMode").entity(String.class).isEqualTo("DISABLED")
                .path("offlineResilienceStatus.liveHardwareDispatchMode").entity(String.class).isEqualTo("DISABLED")
                .path("offlineResilienceStatus.universalOfflineStartAllowed").entity(Boolean.class).isEqualTo(false)
                .path("offlineResilienceStatus.remoteCommandWhileOfflineAllowed").entity(Boolean.class).isEqualTo(false)
                .path("offlineResilienceStatus.localOfflineAuthorizationAllowed").entity(Boolean.class).isEqualTo(false);

        verify(tenantAuthorizationService).assertAuthorized("org-a", Permission.ORG_READ);
    }

    @Test
    void shouldMarkPendingDisconnectUncertainWithoutSettlement() {
        when(offlineResiliencePolicyService.dispositionForDisconnect(eq(CommandStatus.PENDING), eq("txn-1")))
                .thenReturn(new OfflineDisconnectDisposition(
                        true,
                        true,
                        false,
                        false,
                        DisconnectBillingPosture.QUEUE_RECONCILIATION_CANDIDATE,
                        "PENDING command marked uncertain on disconnect; no definitive billing"
                ));

        graphQlTester.document("""
                query {
                  offlineDisconnectDisposition(input: {
                    organizationId: "org-a"
                    commandStatus: PENDING
                    transactionId: "txn-1"
                  }) {
                    markPendingCommandUncertain
                    queueReconciliationCandidate
                    allowRemoteCommandDispatch
                    allowUniversalOfflineStart
                    billingPosture
                  }
                }
                """)
                .execute()
                .path("offlineDisconnectDisposition.markPendingCommandUncertain").entity(Boolean.class).isEqualTo(true)
                .path("offlineDisconnectDisposition.queueReconciliationCandidate").entity(Boolean.class).isEqualTo(true)
                .path("offlineDisconnectDisposition.allowRemoteCommandDispatch").entity(Boolean.class).isEqualTo(false)
                .path("offlineDisconnectDisposition.allowUniversalOfflineStart").entity(Boolean.class).isEqualTo(false)
                .path("offlineDisconnectDisposition.billingPosture").entity(String.class)
                .isEqualTo("QUEUE_RECONCILIATION_CANDIDATE");

        verify(offlineResiliencePolicyService).dispositionForDisconnect(CommandStatus.PENDING, "txn-1");
    }
}
