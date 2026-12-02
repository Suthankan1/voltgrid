package com.voltgrid.station.api.graphql;

import com.voltgrid.station.api.security.SecurityContext;
import com.voltgrid.station.application.ocpi.OcpiReadinessService;
import com.voltgrid.station.application.ocpi.OcpiStore;
import com.voltgrid.station.application.security.TenantAuthorizationService;
import com.voltgrid.station.domain.ocpi.OcpiCredentialHandshake;
import com.voltgrid.station.domain.ocpi.OcpiCredentialStatus;
import com.voltgrid.station.domain.ocpi.OcpiRole;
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

@GraphQlTest(OcpiGraphQlController.class)
@Import(StationGraphQlExceptionHandler.class)
class OcpiGraphQlControllerTests {

    @Autowired
    private GraphQlTester graphQlTester;

    @MockitoBean
    private OcpiReadinessService ocpiReadinessService;

    @MockitoBean
    private OcpiStore ocpiStore;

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
    void shouldReportLiveSyncDisabled() {
        graphQlTester.document("""
                query {
                  ocpiStatus(organizationId: "org-a") {
                    activationMode
                    targetVersion
                    livePartnerSyncAllowed
                    sandboxNegotiationAllowed
                  }
                }
                """)
                .execute()
                .path("ocpiStatus.activationMode").entity(String.class).isEqualTo("DISABLED")
                .path("ocpiStatus.targetVersion").entity(String.class).isEqualTo("2.3")
                .path("ocpiStatus.livePartnerSyncAllowed").entity(Boolean.class).isEqualTo(false);

        verify(tenantAuthorizationService).assertAuthorized("org-a", Permission.ORG_READ);
    }

    @Test
    void shouldNegotiateSandboxCredentialsWithoutLiveSync() {
        when(ocpiReadinessService.negotiateSandboxCredentials(
                eq("org-a"), eq(OcpiRole.CPO), eq("NL*ABC"), eq("token-a-secret"),
                eq(true), eq(true)
        )).thenReturn(sampleHandshake());

        graphQlTester.document("""
                mutation {
                  negotiateSandboxOcpiCredentials(input: {
                    organizationId: "org-a"
                    role: CPO
                    partnerPartyId: "NL*ABC"
                    tokenAMaterial: "token-a-secret"
                    request221Compatibility: true
                    acceptVersionsEndpoint: true
                  }) {
                    id
                    status
                    liveSyncAuthorized
                    modulesLiveEnabled
                  }
                }
                """)
                .execute()
                .path("negotiateSandboxOcpiCredentials.id").entity(String.class).isEqualTo("ocpi_1")
                .path("negotiateSandboxOcpiCredentials.liveSyncAuthorized").entity(Boolean.class).isEqualTo(false)
                .path("negotiateSandboxOcpiCredentials.status").entity(String.class).isEqualTo("SANDBOX_NEGOTIATED");

        verify(tenantAuthorizationService).assertAuthorized("org-a", Permission.ORG_MANAGE);
    }

    @Test
    void shouldListOrgHandshakes() {
        when(ocpiStore.listByOrganization("org-a")).thenReturn(List.of(sampleHandshake()));

        graphQlTester.document("""
                query {
                  ocpiCredentialHandshakes(organizationId: "org-a") {
                    id
                    liveSyncAuthorized
                  }
                }
                """)
                .execute()
                .path("ocpiCredentialHandshakes[0].id").entity(String.class).isEqualTo("ocpi_1")
                .path("ocpiCredentialHandshakes[0].liveSyncAuthorized").entity(Boolean.class).isEqualTo(false);
    }

    private static OcpiCredentialHandshake sampleHandshake() {
        Instant now = Instant.parse("2026-12-01T10:00:00Z");
        return new OcpiCredentialHandshake(
                "ocpi_1", "org-a", OcpiRole.CPO, "NL*ABC", "2.3", true,
                "a".repeat(64), null,
                OcpiReadinessService.ADVERTISED_MODULES, Set.of(),
                OcpiCredentialStatus.SANDBOX_NEGOTIATED, false,
                "Sandbox negotiated; live sync DISABLED",
                1, now, now
        );
    }
}
