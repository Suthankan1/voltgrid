package com.voltgrid.station.api.graphql;

import com.voltgrid.station.api.security.SecurityContext;
import com.voltgrid.station.application.gateway.LicensedGatewayService;
import com.voltgrid.station.application.gateway.LicensedGatewayStore;
import com.voltgrid.station.application.security.TenantAuthorizationService;
import com.voltgrid.station.domain.gateway.GatewayIntentStatus;
import com.voltgrid.station.domain.gateway.GatewayPaymentOption;
import com.voltgrid.station.domain.gateway.LicensedGatewayPaymentIntent;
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

@GraphQlTest(LicensedGatewayGraphQlController.class)
@Import(StationGraphQlExceptionHandler.class)
class LicensedGatewayGraphQlControllerTests {

    @Autowired
    private GraphQlTester graphQlTester;

    @MockitoBean
    private LicensedGatewayService licensedGatewayService;

    @MockitoBean
    private LicensedGatewayStore licensedGatewayStore;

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
                  licensedGatewayStatus(organizationId: "org-a") {
                    liveMode
                    liveCaptureAllowed
                    sandboxIntentsAllowed
                    panCvvAccepted
                    compliantPaymentOptions
                  }
                }
                """)
                .execute()
                .path("licensedGatewayStatus.liveMode").entity(String.class).isEqualTo("DISABLED")
                .path("licensedGatewayStatus.liveCaptureAllowed").entity(Boolean.class).isEqualTo(false)
                .path("licensedGatewayStatus.sandboxIntentsAllowed").entity(Boolean.class).isEqualTo(true)
                .path("licensedGatewayStatus.panCvvAccepted").entity(Boolean.class).isEqualTo(false);

        verify(tenantAuthorizationService).assertAuthorized("org-a", Permission.ORG_READ);
    }

    @Test
    void shouldCreateSandboxIntentWithoutLiveCapture() {
        LicensedGatewayPaymentIntent intent = sampleIntent(GatewayIntentStatus.CREATED_SANDBOX);
        when(licensedGatewayService.createSandboxIntent(
                eq("org-a"),
                eq("idem-1"),
                eq("sess-1"),
                eq(GatewayPaymentOption.HOSTED_CARD_CHECKOUT),
                eq(new BigDecimal("1500.00")),
                isNull()
        )).thenReturn(intent);

        graphQlTester.document("""
                mutation {
                  createSandboxLicensedGatewayIntent(input: {
                    organizationId: "org-a"
                    idempotencyKey: "idem-1"
                    sessionOrOrderId: "sess-1"
                    paymentOption: HOSTED_CARD_CHECKOUT
                    amountLkr: "1500.00"
                  }) {
                    id
                    status
                    liveCaptureAuthorized
                    amountLkr
                  }
                }
                """)
                .execute()
                .path("createSandboxLicensedGatewayIntent.id").entity(String.class).isEqualTo("lgw_1")
                .path("createSandboxLicensedGatewayIntent.liveCaptureAuthorized").entity(Boolean.class).isEqualTo(false)
                .path("createSandboxLicensedGatewayIntent.status").entity(String.class).isEqualTo("CREATED_SANDBOX");

        verify(tenantAuthorizationService).assertAuthorized("org-a", Permission.ORG_MANAGE);
    }

    @Test
    void shouldLoadOrgScopedIntent() {
        when(licensedGatewayStore.findById("lgw_1")).thenReturn(Optional.of(
                sampleIntent(GatewayIntentStatus.PENDING_SANDBOX)
        ));

        graphQlTester.document("""
                query {
                  licensedGatewayIntent(organizationId: "org-a", intentId: "lgw_1") {
                    id
                    status
                    liveCaptureAuthorized
                  }
                }
                """)
                .execute()
                .path("licensedGatewayIntent.id").entity(String.class).isEqualTo("lgw_1")
                .path("licensedGatewayIntent.liveCaptureAuthorized").entity(Boolean.class).isEqualTo(false);
    }

    private static LicensedGatewayPaymentIntent sampleIntent(GatewayIntentStatus status) {
        Instant now = Instant.parse("2026-12-01T10:00:00Z");
        return new LicensedGatewayPaymentIntent(
                "lgw_1",
                "org-a",
                "idem-1",
                "sess-1",
                GatewayPaymentOption.HOSTED_CARD_CHECKOUT,
                new BigDecimal("1500.00"),
                "LKR",
                now.plusSeconds(1800),
                status,
                "sandbox_hosted_card_checkout",
                "nonce_abc",
                false,
                "Sandbox gateway intent; live provider capture DISABLED; no PAN/CVV stored",
                1,
                now,
                now
        );
    }
}
