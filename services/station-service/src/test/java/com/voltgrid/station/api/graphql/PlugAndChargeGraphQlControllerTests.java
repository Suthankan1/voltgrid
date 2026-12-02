package com.voltgrid.station.api.graphql;

import com.voltgrid.station.api.security.SecurityContext;
import com.voltgrid.station.application.AuthorizationClient;
import com.voltgrid.station.application.PlugAndChargeActivationDisabledException;
import com.voltgrid.station.application.PlugAndChargeCertificateView;
import com.voltgrid.station.application.PlugAndChargeStatusView;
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

import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@GraphQlTest(PlugAndChargeGraphQlController.class)
@Import(StationGraphQlExceptionHandler.class)
class PlugAndChargeGraphQlControllerTests {

    @Autowired
    private GraphQlTester graphQlTester;

    @MockitoBean
    private AuthorizationClient authorizationClient;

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
    void shouldReportActivationDisabled() {
        when(authorizationClient.plugAndChargeStatus("org-a")).thenReturn(new PlugAndChargeStatusView(
                "DISABLED", false, false, false, true
        ));

        graphQlTester.document("""
                query {
                  plugAndChargeStatus(organizationId: "org-a") {
                    activationMode
                    productionActivationAllowed
                    productionCertificateIssuanceAllowed
                    liveSessionAuthorizationAllowed
                    sandboxRegistrationAllowed
                  }
                }
                """)
                .execute()
                .path("plugAndChargeStatus.activationMode").entity(String.class).isEqualTo("DISABLED")
                .path("plugAndChargeStatus.productionActivationAllowed").entity(Boolean.class).isEqualTo(false)
                .path("plugAndChargeStatus.sandboxRegistrationAllowed").entity(Boolean.class).isEqualTo(true);

        verify(tenantAuthorizationService).assertAuthorized("org-a", Permission.ORG_READ);
    }

    @Test
    void shouldRegisterSandboxCertificate() {
        when(authorizationClient.registerSandboxPlugAndChargeCertificate(
                eq("org-a"), eq("CONTRACT"), eq("contract-1"), eq("pem-material"),
                eq("issuer-fp"), eq("2026-01-01T00:00:00Z"), eq("2027-01-01T00:00:00Z"),
                eq(true), eq(false), eq("contract-1")
        )).thenReturn(sampleCert());

        graphQlTester.document("""
                mutation {
                  registerSandboxPlugAndChargeCertificate(input: {
                    organizationId: "org-a"
                    kind: "CONTRACT"
                    subjectIdentity: "contract-1"
                    certificateMaterialForFingerprint: "pem-material"
                    issuerFingerprintSha256: "issuer-fp"
                    notBefore: "2026-01-01T00:00:00Z"
                    notAfter: "2027-01-01T00:00:00Z"
                    chainLinksToIssuer: true
                    markedRevoked: false
                  }) {
                    id
                    status
                    productionActivated
                  }
                }
                """)
                .execute()
                .path("registerSandboxPlugAndChargeCertificate.id").entity(String.class).isEqualTo("pnc_1")
                .path("registerSandboxPlugAndChargeCertificate.status").entity(String.class).isEqualTo("VERIFIED_SANDBOX")
                .path("registerSandboxPlugAndChargeCertificate.productionActivated").entity(Boolean.class).isEqualTo(false);

        verify(tenantAuthorizationService).assertAuthorized("org-a", Permission.ORG_MANAGE);
    }

    @Test
    void shouldListCertificates() {
        when(authorizationClient.listPlugAndChargeCertificates("org-a")).thenReturn(List.of(sampleCert()));

        graphQlTester.document("""
                query {
                  plugAndChargeCertificates(organizationId: "org-a") {
                    id
                    fingerprintSha256
                  }
                }
                """)
                .execute()
                .path("plugAndChargeCertificates[0].id").entity(String.class).isEqualTo("pnc_1");
    }

    @Test
    void shouldRejectProductionActivationWhileDisabled() {
        doThrow(new PlugAndChargeActivationDisabledException(
                "Plug & Charge activation is DISABLED until verified PKI/hardware partners approve"
        )).when(authorizationClient).activatePlugAndChargeProduction("org-a", "pnc_1");

        graphQlTester.document("""
                mutation {
                  activatePlugAndChargeProduction(input: {
                    organizationId: "org-a"
                    certificateId: "pnc_1"
                  })
                }
                """)
                .execute()
                .errors()
                .satisfy(errors -> {
                    org.assertj.core.api.Assertions.assertThat(errors).isNotEmpty();
                    org.assertj.core.api.Assertions.assertThat(errors.get(0).getExtensions().get("code"))
                            .isEqualTo("PLUG_AND_CHARGE_ACTIVATION_DISABLED");
                });
    }

    private static PlugAndChargeCertificateView sampleCert() {
        return new PlugAndChargeCertificateView(
                "pnc_1", "org-a", "CONTRACT", "contract-1",
                "aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa",
                "bbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbb",
                "2026-01-01T00:00:00Z", "2027-01-01T00:00:00Z",
                "VERIFIED_SANDBOX", true, false, false,
                "Sandbox verified", 1,
                "2026-12-01T10:00:00Z", "2026-12-01T10:00:00Z"
        );
    }
}
