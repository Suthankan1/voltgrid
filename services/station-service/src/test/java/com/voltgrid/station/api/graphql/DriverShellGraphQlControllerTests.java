package com.voltgrid.station.api.graphql;

import com.voltgrid.station.api.security.SecurityContext;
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
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@GraphQlTest(DriverShellGraphQlController.class)
@Import(StationGraphQlExceptionHandler.class)
class DriverShellGraphQlControllerTests {

    @Autowired
    private GraphQlTester graphQlTester;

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
    void shouldReportLiveActionsDisabled() {
        graphQlTester.document("""
                query {
                  driverShellStatus(organizationId: "org-a") {
                    liveRemoteStartStop
                    licensedPaymentCapture
                    licensedMapTiles
                    offlineSensitiveFinancialCache
                    shellRoutesDocumented
                  }
                }
                """)
                .execute()
                .path("driverShellStatus.liveRemoteStartStop").entity(Boolean.class).isEqualTo(false)
                .path("driverShellStatus.licensedPaymentCapture").entity(Boolean.class).isEqualTo(false)
                .path("driverShellStatus.licensedMapTiles").entity(Boolean.class).isEqualTo(false)
                .path("driverShellStatus.offlineSensitiveFinancialCache").entity(Boolean.class).isEqualTo(false)
                .path("driverShellStatus.shellRoutesDocumented").entity(Boolean.class).isEqualTo(true);

        verify(tenantAuthorizationService).assertAuthorized("org-a", Permission.ORG_READ);
    }
}
