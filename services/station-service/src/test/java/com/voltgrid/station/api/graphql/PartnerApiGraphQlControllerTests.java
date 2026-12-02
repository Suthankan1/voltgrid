package com.voltgrid.station.api.graphql;

import com.voltgrid.station.api.security.SecurityContext;
import com.voltgrid.station.application.partner.PartnerApiReadinessService;
import com.voltgrid.station.application.partner.PartnerApiStore;
import com.voltgrid.station.application.security.TenantAuthorizationService;
import com.voltgrid.station.domain.partner.PartnerApiClient;
import com.voltgrid.station.domain.partner.PartnerClientStatus;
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
import java.util.Set;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@GraphQlTest(PartnerApiGraphQlController.class)
@Import(StationGraphQlExceptionHandler.class)
class PartnerApiGraphQlControllerTests {

    @Autowired
    private GraphQlTester graphQlTester;

    @MockitoBean
    private PartnerApiReadinessService partnerApiReadinessService;

    @MockitoBean
    private PartnerApiStore partnerApiStore;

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
    void shouldReportLiveTrafficDisabled() {
        graphQlTester.document("""
                query {
                  partnerApiStatus(organizationId: "org-a") {
                    activationMode
                    livePartnerTrafficAllowed
                    sandboxRegistrationAllowed
                    maxQuotaPerMinute
                  }
                }
                """)
                .execute()
                .path("partnerApiStatus.activationMode").entity(String.class).isEqualTo("DISABLED")
                .path("partnerApiStatus.livePartnerTrafficAllowed").entity(Boolean.class).isEqualTo(false)
                .path("partnerApiStatus.sandboxRegistrationAllowed").entity(Boolean.class).isEqualTo(true);

        verify(tenantAuthorizationService).assertAuthorized("org-a", Permission.ORG_READ);
    }

    @Test
    void shouldRegisterSandboxClientWithoutLiveTraffic() {
        when(partnerApiReadinessService.registerSandboxClient(
                eq("org-a"), eq("key-1"), eq("secret-material"),
                eq(Set.of("locations:read")), eq(60), eq("idem-1")
        )).thenReturn(sampleClient());

        graphQlTester.document("""
                mutation {
                  registerSandboxPartnerApiClient(input: {
                    organizationId: "org-a"
                    clientKeyId: "key-1"
                    rawApiKeyMaterial: "secret-material"
                    scopes: ["locations:read"]
                    quotaPerMinute: 60
                    idempotencyKey: "idem-1"
                  }) {
                    id
                    liveTrafficAuthorized
                    status
                  }
                }
                """)
                .execute()
                .path("registerSandboxPartnerApiClient.id").entity(String.class).isEqualTo("pac_1")
                .path("registerSandboxPartnerApiClient.liveTrafficAuthorized").entity(Boolean.class).isEqualTo(false)
                .path("registerSandboxPartnerApiClient.status").entity(String.class).isEqualTo("SANDBOX_READY");

        verify(tenantAuthorizationService).assertAuthorized("org-a", Permission.ORG_MANAGE);
    }

    @Test
    void shouldListOrgClients() {
        when(partnerApiStore.listClients("org-a")).thenReturn(List.of(sampleClient()));

        graphQlTester.document("""
                query {
                  partnerApiClients(organizationId: "org-a") {
                    id
                    liveTrafficAuthorized
                  }
                }
                """)
                .execute()
                .path("partnerApiClients[0].id").entity(String.class).isEqualTo("pac_1")
                .path("partnerApiClients[0].liveTrafficAuthorized").entity(Boolean.class).isEqualTo(false);
    }

    private static PartnerApiClient sampleClient() {
        Instant now = Instant.parse("2026-12-01T10:00:00Z");
        return new PartnerApiClient(
                "pac_1", "org-a", "key-1", "a".repeat(64),
                Set.of("locations:read"), 60,
                PartnerClientStatus.SANDBOX_READY, false,
                "Sandbox partner client registered; live traffic DISABLED",
                1, now, now
        );
    }
}
