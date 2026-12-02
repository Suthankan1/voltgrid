package com.voltgrid.station.api.graphql;

import com.voltgrid.station.api.security.SecurityContext;
import com.voltgrid.station.application.ocpi.OcpiReadinessService;
import com.voltgrid.station.application.ocpi.OcpiStore;
import com.voltgrid.station.application.security.TenantAccessDeniedException;
import com.voltgrid.station.application.security.TenantAuthorizationService;
import com.voltgrid.station.domain.ocpi.OcpiRole;
import com.voltgrid.station.domain.security.AuthenticatedUser;
import com.voltgrid.station.domain.security.Permission;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.stereotype.Controller;

import java.util.List;

/**
 * INT-01 OCPI GraphQL surface.
 * Live partner sync stays DISABLED; sandbox credentials/version negotiation only.
 */
@Controller
public class OcpiGraphQlController {

    private final OcpiReadinessService ocpiReadinessService;
    private final OcpiStore ocpiStore;
    private final TenantAuthorizationService tenantAuthorizationService;

    public OcpiGraphQlController(
            OcpiReadinessService ocpiReadinessService,
            OcpiStore ocpiStore,
            TenantAuthorizationService tenantAuthorizationService
    ) {
        this.ocpiReadinessService = ocpiReadinessService;
        this.ocpiStore = ocpiStore;
        this.tenantAuthorizationService = tenantAuthorizationService;
    }

    @QueryMapping
    public OcpiStatusView ocpiStatus(@Argument String organizationId) {
        String org = tenantAuthorizationService.resolveAuthorizedOrganizationId(organizationId);
        tenantAuthorizationService.assertAuthorized(org, Permission.ORG_READ);
        requireCurrentUserId(org);
        return OcpiStatusView.current();
    }

    @QueryMapping
    public List<OcpiCredentialHandshakeView> ocpiCredentialHandshakes(@Argument String organizationId) {
        String org = tenantAuthorizationService.resolveAuthorizedOrganizationId(organizationId);
        tenantAuthorizationService.assertAuthorized(org, Permission.ORG_READ);
        requireCurrentUserId(org);
        return ocpiStore.listByOrganization(org).stream()
                .map(OcpiCredentialHandshakeView::from)
                .toList();
    }

    @QueryMapping
    public OcpiCredentialHandshakeView ocpiCredentialHandshake(
            @Argument String organizationId,
            @Argument String handshakeId
    ) {
        String org = tenantAuthorizationService.resolveAuthorizedOrganizationId(organizationId);
        tenantAuthorizationService.assertAuthorized(org, Permission.ORG_READ);
        requireCurrentUserId(org);
        return ocpiStore.findById(handshakeId)
                .filter(handshake -> handshake.organizationId().equals(org))
                .map(OcpiCredentialHandshakeView::from)
                .orElse(null);
    }

    @MutationMapping
    public OcpiCredentialHandshakeView negotiateSandboxOcpiCredentials(
            @Argument NegotiateSandboxOcpiCredentialsInput input
    ) {
        String org = tenantAuthorizationService.resolveAuthorizedOrganizationId(input.organizationId());
        tenantAuthorizationService.assertAuthorized(org, Permission.ORG_MANAGE);
        requireCurrentUserId(org);
        boolean compat = Boolean.TRUE.equals(input.request221Compatibility());
        boolean acceptVersions = input.acceptVersionsEndpoint() == null
                || Boolean.TRUE.equals(input.acceptVersionsEndpoint());
        return OcpiCredentialHandshakeView.from(ocpiReadinessService.negotiateSandboxCredentials(
                org,
                parseRole(input.role()),
                input.partnerPartyId(),
                input.tokenAMaterial(),
                compat,
                acceptVersions
        ));
    }

    private static OcpiRole parseRole(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new IllegalArgumentException("role is required");
        }
        try {
            return OcpiRole.valueOf(raw.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("Unsupported OCPI role: " + raw);
        }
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
