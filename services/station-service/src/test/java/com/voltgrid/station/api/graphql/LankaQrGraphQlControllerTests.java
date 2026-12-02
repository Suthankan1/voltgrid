package com.voltgrid.station.api.graphql;

import com.voltgrid.station.api.security.SecurityContext;
import com.voltgrid.station.application.lankaqr.LankaQrService;
import com.voltgrid.station.application.lankaqr.LankaQrStore;
import com.voltgrid.station.application.security.TenantAuthorizationService;
import com.voltgrid.station.domain.lankaqr.LankaQrIntentStatus;
import com.voltgrid.station.domain.lankaqr.LankaQrPaymentIntent;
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

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;
import java.util.Set;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@GraphQlTest(LankaQrGraphQlController.class)
@Import(StationGraphQlExceptionHandler.class)
class LankaQrGraphQlControllerTests {

    @Autowired
    private GraphQlTester graphQlTester;

    @MockitoBean
    private LankaQrService lankaQrService;

    @MockitoBean
    private LankaQrStore lankaQrStore;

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
    void shouldReportLiveCaptureDisabled() {
        graphQlTester.document("""
                query {
                  lankaQrStatus(organizationId: "org-a") {
                    captureMode
                    liveCaptureAllowed
                    sandboxIntentsAllowed
                  }
                }
                """)
                .execute()
                .path("lankaQrStatus.captureMode").entity(String.class).isEqualTo("DISABLED")
                .path("lankaQrStatus.liveCaptureAllowed").entity(Boolean.class).isEqualTo(false)
                .path("lankaQrStatus.sandboxIntentsAllowed").entity(Boolean.class).isEqualTo(true);

        verify(tenantAuthorizationService).assertAuthorized("org-a", Permission.ORG_READ);
    }

    @Test
    void shouldCreateSandboxIntentWithoutLiveCapture() {
        when(lankaQrService.createSandboxIntent(
                eq("org-a"), eq("ord-1"), eq("sess-1"), eq(new BigDecimal("750.00")), isNull()
        )).thenReturn(sampleIntent(LankaQrIntentStatus.CREATED_SANDBOX));

        graphQlTester.document("""
                mutation {
                  createSandboxLankaQrIntent(input: {
                    organizationId: "org-a"
                    orderReference: "ord-1"
                    sessionOrOrderId: "sess-1"
                    amountLkr: "750.00"
                  }) {
                    id
                    status
                    liveCaptureAuthorized
                  }
                }
                """)
                .execute()
                .path("createSandboxLankaQrIntent.id").entity(String.class).isEqualTo("lqr_1")
                .path("createSandboxLankaQrIntent.liveCaptureAuthorized").entity(Boolean.class).isEqualTo(false);

        verify(tenantAuthorizationService).assertAuthorized("org-a", Permission.ORG_MANAGE);
    }

    @Test
    void shouldLoadOrgScopedIntent() {
        when(lankaQrStore.findById("lqr_1")).thenReturn(Optional.of(sampleIntent(LankaQrIntentStatus.CREATED_SANDBOX)));

        graphQlTester.document("""
                query {
                  lankaQrIntent(organizationId: "org-a", intentId: "lqr_1") {
                    id
                    liveCaptureAuthorized
                  }
                }
                """)
                .execute()
                .path("lankaQrIntent.id").entity(String.class).isEqualTo("lqr_1")
                .path("lankaQrIntent.liveCaptureAuthorized").entity(Boolean.class).isEqualTo(false);
    }

    private static LankaQrPaymentIntent sampleIntent(LankaQrIntentStatus status) {
        Instant now = Instant.parse("2026-12-01T10:00:00Z");
        return new LankaQrPaymentIntent(
                "lqr_1", "org-a", "ord-1", "sess-1",
                new BigDecimal("750.00"), now.plusSeconds(900),
                status, false,
                "Sandbox QR intent; live LANKAQR capture DISABLED",
                1, now, now
        );
    }
}
