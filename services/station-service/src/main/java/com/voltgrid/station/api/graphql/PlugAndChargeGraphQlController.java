package com.voltgrid.station.api.graphql;

import com.voltgrid.station.api.security.SecurityContext;
import com.voltgrid.station.application.AuthorizationClient;
import com.voltgrid.station.application.PlugAndChargeCertificateView;
import com.voltgrid.station.application.security.TenantAccessDeniedException;
import com.voltgrid.station.application.security.TenantAuthorizationService;
import com.voltgrid.station.domain.security.AuthenticatedUser;
import com.voltgrid.station.domain.security.Permission;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.stereotype.Controller;

import java.util.List;

/**
 * INT-04 Plug & Charge GraphQL surface (AUTH-01 style via AuthorizationClient/gRPC).
 * Production activation and live session authorization stay DISABLED.
 */
@Controller
public class PlugAndChargeGraphQlController {

    private final AuthorizationClient authorizationClient;
    private final TenantAuthorizationService tenantAuthorizationService;

    public PlugAndChargeGraphQlController(
            @Autowired(required = false) AuthorizationClient authorizationClient,
            TenantAuthorizationService tenantAuthorizationService
    ) {
        this.authorizationClient = authorizationClient;
        this.tenantAuthorizationService = tenantAuthorizationService;
    }

    @QueryMapping
    public PlugAndChargeStatusGraphqlView plugAndChargeStatus(@Argument String organizationId) {
        String org = tenantAuthorizationService.resolveAuthorizedOrganizationId(organizationId);
        tenantAuthorizationService.assertAuthorized(org, Permission.ORG_READ);
        requireCurrentUserId(org);
        var status = requireAuthorizationClient().plugAndChargeStatus(org);
        return PlugAndChargeStatusGraphqlView.from(status);
    }

    @QueryMapping
    public List<PlugAndChargeCertificateGraphqlView> plugAndChargeCertificates(@Argument String organizationId) {
        String org = tenantAuthorizationService.resolveAuthorizedOrganizationId(organizationId);
        tenantAuthorizationService.assertAuthorized(org, Permission.ORG_READ);
        requireCurrentUserId(org);
        return requireAuthorizationClient().listPlugAndChargeCertificates(org).stream()
                .map(PlugAndChargeCertificateGraphqlView::from)
                .toList();
    }

    @QueryMapping
    public PlugAndChargeCertificateGraphqlView plugAndChargeCertificate(
            @Argument String organizationId,
            @Argument String certificateId
    ) {
        String org = tenantAuthorizationService.resolveAuthorizedOrganizationId(organizationId);
        tenantAuthorizationService.assertAuthorized(org, Permission.ORG_READ);
        requireCurrentUserId(org);
        return requireAuthorizationClient().getPlugAndChargeCertificate(org, certificateId)
                .map(PlugAndChargeCertificateGraphqlView::from)
                .orElse(null);
    }

    @MutationMapping
    public PlugAndChargeCertificateGraphqlView registerSandboxPlugAndChargeCertificate(
            @Argument RegisterSandboxPlugAndChargeCertificateInput input
    ) {
        String org = tenantAuthorizationService.resolveAuthorizedOrganizationId(input.organizationId());
        tenantAuthorizationService.assertAuthorized(org, Permission.ORG_MANAGE);
        requireCurrentUserId(org);
        PlugAndChargeCertificateView view = requireAuthorizationClient().registerSandboxPlugAndChargeCertificate(
                org,
                input.kind(),
                input.subjectIdentity(),
                input.certificateMaterialForFingerprint(),
                input.issuerFingerprintSha256(),
                input.notBefore(),
                input.notAfter(),
                Boolean.TRUE.equals(input.chainLinksToIssuer()),
                Boolean.TRUE.equals(input.markedRevoked()),
                input.expectedSubjectIdentity() == null || input.expectedSubjectIdentity().isBlank()
                        ? input.subjectIdentity()
                        : input.expectedSubjectIdentity()
        );
        return PlugAndChargeCertificateGraphqlView.from(view);
    }

    @MutationMapping
    public PlugAndChargeCertificateGraphqlView rotateSandboxPlugAndChargeCertificate(
            @Argument RotateSandboxPlugAndChargeCertificateInput input
    ) {
        String org = tenantAuthorizationService.resolveAuthorizedOrganizationId(input.organizationId());
        tenantAuthorizationService.assertAuthorized(org, Permission.ORG_MANAGE);
        requireCurrentUserId(org);
        return PlugAndChargeCertificateGraphqlView.from(
                requireAuthorizationClient().rotateSandboxPlugAndChargeCertificate(
                        org,
                        input.certificateId(),
                        input.newCertificateMaterialForFingerprint(),
                        input.notBefore(),
                        input.notAfter()
                )
        );
    }

    @MutationMapping
    public boolean activatePlugAndChargeProduction(@Argument ActivatePlugAndChargeProductionInput input) {
        String org = tenantAuthorizationService.resolveAuthorizedOrganizationId(input.organizationId());
        tenantAuthorizationService.assertAuthorized(org, Permission.ORG_MANAGE);
        requireCurrentUserId(org);
        requireAuthorizationClient().activatePlugAndChargeProduction(org, input.certificateId());
        return true;
    }

    private AuthorizationClient requireAuthorizationClient() {
        if (authorizationClient == null) {
            throw new IllegalStateException("AuthorizationClient unavailable");
        }
        return authorizationClient;
    }

    private static String requireCurrentUserId(String organizationId) {
        AuthenticatedUser user = SecurityContext.get();
        if (user == null || user.userId() == null || user.userId().isBlank()) {
            throw TenantAccessDeniedException.of(
                    "Authenticated operator required",
                    "ACCESS_DENIED",
                    organizationId,
                    "ORGANIZATION",
                    organizationId,
                    Permission.ORG_READ.name()
            );
        }
        return user.userId();
    }
}
