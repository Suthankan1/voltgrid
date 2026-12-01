package com.voltgrid.station.api.graphql;

import com.voltgrid.station.api.security.SecurityContext;
import com.voltgrid.station.application.host.HostPortalQueryService;
import com.voltgrid.station.application.security.TenantAccessDeniedException;
import com.voltgrid.station.application.security.TenantAuthorizationService;
import com.voltgrid.station.domain.security.AuthenticatedUser;
import com.voltgrid.station.domain.security.Permission;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.stereotype.Controller;

import java.util.List;

/**
 * HOST-01 read-only host portal GraphQL surface.
 * Finance views stay DISABLED; missing/stale observations never invent uptime.
 */
@Controller
public class HostPortalGraphQlController {

    private final HostPortalQueryService hostPortalQueryService;
    private final TenantAuthorizationService tenantAuthorizationService;

    public HostPortalGraphQlController(
            HostPortalQueryService hostPortalQueryService,
            TenantAuthorizationService tenantAuthorizationService
    ) {
        this.hostPortalQueryService = hostPortalQueryService;
        this.tenantAuthorizationService = tenantAuthorizationService;
    }

    @QueryMapping
    public HostPortalStatusView hostPortalStatus(@Argument String organizationId) {
        String org = tenantAuthorizationService.resolveAuthorizedOrganizationId(organizationId);
        tenantAuthorizationService.assertAuthorized(org, Permission.SITE_READ);
        requireCurrentUserId(org);
        return HostPortalStatusView.current();
    }

    @QueryMapping
    public List<HostSiteOperationalSnapshotView> hostOwnedSites(@Argument String organizationId) {
        String org = tenantAuthorizationService.resolveAuthorizedOrganizationId(organizationId);
        tenantAuthorizationService.assertAuthorized(org, Permission.SITE_READ);
        String userId = requireCurrentUserId(org);
        return hostPortalQueryService.listOwnedSites(org, userId).stream()
                .map(HostSiteOperationalSnapshotView::from)
                .toList();
    }

    @QueryMapping
    public HostSiteOperationalSnapshotView hostOwnedSite(
            @Argument String organizationId,
            @Argument String siteId
    ) {
        String org = tenantAuthorizationService.resolveAuthorizedOrganizationId(organizationId);
        tenantAuthorizationService.assertAuthorized(org, Permission.SITE_READ);
        String userId = requireCurrentUserId(org);
        return HostSiteOperationalSnapshotView.from(
                hostPortalQueryService.getOwnedSite(org, siteId, userId)
        );
    }

    /**
     * Fail-closed finance gate. Always throws {@code HostFinanceDisabledException} while DISABLED.
     */
    @QueryMapping
    public HostFinanceView hostFinanceView(
            @Argument String organizationId,
            @Argument String siteId
    ) {
        String org = tenantAuthorizationService.resolveAuthorizedOrganizationId(organizationId);
        tenantAuthorizationService.assertAuthorized(org, Permission.SITE_READ);
        String userId = requireCurrentUserId(org);
        // Throws HostFinanceDisabledException while DISABLED.
        hostPortalQueryService.getFinanceView(org, siteId, userId);
        return new HostFinanceView(HostPortalQueryService.FINANCE_VIEW_MODE.name(), false);
    }

    private static String requireCurrentUserId(String organizationId) {
        AuthenticatedUser user = SecurityContext.get();
        if (user == null || user.userId() == null || user.userId().isBlank()) {
            throw TenantAccessDeniedException.of(
                    "Authenticated host user required",
                    "ACCESS_DENIED",
                    organizationId,
                    "ORGANIZATION",
                    organizationId,
                    Permission.SITE_READ.name()
            );
        }
        return user.userId();
    }
}
