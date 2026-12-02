package com.voltgrid.station.api.graphql;

import com.voltgrid.station.api.security.SecurityContext;
import com.voltgrid.station.application.auth.OfflineIdTokenLocalListPolicyService;
import com.voltgrid.station.application.security.TenantAuthorizationService;
import com.voltgrid.station.domain.auth.OfflineLocalListMode;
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
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@GraphQlTest(OfflineIdTokenLocalListGraphQlController.class)
@Import(StationGraphQlExceptionHandler.class)
class OfflineIdTokenLocalListGraphQlControllerTests {

    @Autowired
    private GraphQlTester graphQlTester;

    @MockitoBean
    private OfflineIdTokenLocalListPolicyService offlineIdTokenLocalListPolicyService;

    @MockitoBean
    private TenantAuthorizationService tenantAuthorizationService;

    @BeforeEach
    void setUp() {
        when(tenantAuthorizationService.resolveAuthorizedOrganizationId(any())).thenReturn("org-a");
        SecurityContext.set(new AuthenticatedUser("ops-1", "ops@voltgrid.lk", Set.of("ORG_ADMIN"), "org-a"));
        when(offlineIdTokenLocalListPolicyService.offlineLocalListMode())
                .thenReturn(OfflineLocalListMode.DISABLED);
        when(offlineIdTokenLocalListPolicyService.sendLocalListEnabled()).thenReturn(false);
        when(offlineIdTokenLocalListPolicyService.maySyncLocalListToCharger()).thenReturn(false);
        when(offlineIdTokenLocalListPolicyService.mayAuthorizeIdTokenFromLocalListOffline())
                .thenReturn(false);
    }

    @AfterEach
    void tearDown() {
        SecurityContext.clear();
    }

    @Test
    void shouldReportOfflineLocalListDisabled() {
        graphQlTester.document("""
                query {
                  offlineIdTokenLocalListStatus(organizationId: "org-a") {
                    offlineLocalListMode
                    sendLocalListEnabled
                    localListSyncAllowed
                    offlineIdTokenAuthorizationAllowed
                    commercialActivationWired
                  }
                }
                """)
                .execute()
                .path("offlineIdTokenLocalListStatus.offlineLocalListMode")
                .entity(String.class).isEqualTo("DISABLED")
                .path("offlineIdTokenLocalListStatus.sendLocalListEnabled")
                .entity(Boolean.class).isEqualTo(false)
                .path("offlineIdTokenLocalListStatus.localListSyncAllowed")
                .entity(Boolean.class).isEqualTo(false)
                .path("offlineIdTokenLocalListStatus.offlineIdTokenAuthorizationAllowed")
                .entity(Boolean.class).isEqualTo(false)
                .path("offlineIdTokenLocalListStatus.commercialActivationWired")
                .entity(Boolean.class).isEqualTo(false);

        verify(tenantAuthorizationService).assertAuthorized("org-a", Permission.ORG_READ);
    }
}
