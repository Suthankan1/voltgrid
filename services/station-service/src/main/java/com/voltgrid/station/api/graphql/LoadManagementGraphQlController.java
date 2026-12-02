package com.voltgrid.station.api.graphql;

import com.voltgrid.station.api.security.SecurityContext;
import com.voltgrid.station.application.load.LoadManagementService;
import com.voltgrid.station.application.load.LoadManagementStore;
import com.voltgrid.station.application.security.TenantAccessDeniedException;
import com.voltgrid.station.application.security.TenantAuthorizationService;
import com.voltgrid.station.domain.load.SiteImportLimit;
import com.voltgrid.station.domain.security.AuthenticatedUser;
import com.voltgrid.station.domain.security.Permission;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.stereotype.Controller;

import java.time.Instant;
import java.util.List;

/**
 * ENR-01 load management GraphQL surface.
 * Dynamic remote SetChargingProfile stays DISABLED; static import limits/allocations only.
 */
@Controller
public class LoadManagementGraphQlController {

    private final LoadManagementService loadManagementService;
    private final LoadManagementStore loadManagementStore;
    private final TenantAuthorizationService tenantAuthorizationService;

    public LoadManagementGraphQlController(
            LoadManagementService loadManagementService,
            LoadManagementStore loadManagementStore,
            TenantAuthorizationService tenantAuthorizationService
    ) {
        this.loadManagementService = loadManagementService;
        this.loadManagementStore = loadManagementStore;
        this.tenantAuthorizationService = tenantAuthorizationService;
    }

    @QueryMapping
    public LoadManagementStatusView loadManagementStatus(@Argument String organizationId) {
        String org = tenantAuthorizationService.resolveAuthorizedOrganizationId(organizationId);
        tenantAuthorizationService.assertAuthorized(org, Permission.ORG_READ);
        requireCurrentUserId(org);
        return LoadManagementStatusView.current();
    }

    @QueryMapping
    public SiteImportLimitView siteImportLimit(
            @Argument String organizationId,
            @Argument String siteId
    ) {
        String org = tenantAuthorizationService.resolveAuthorizedOrganizationId(organizationId);
        tenantAuthorizationService.assertAuthorized(org, Permission.ORG_READ);
        requireCurrentUserId(org);
        return loadManagementStore.findActiveLimit(siteId)
                .filter(limit -> limit.organizationId().equals(org))
                .map(SiteImportLimitView::from)
                .orElse(null);
    }

    @QueryMapping
    public List<StaticLoadAllocationView> siteStaticLoadAllocations(
            @Argument String organizationId,
            @Argument String siteId
    ) {
        String org = tenantAuthorizationService.resolveAuthorizedOrganizationId(organizationId);
        tenantAuthorizationService.assertAuthorized(org, Permission.ORG_READ);
        requireCurrentUserId(org);
        SiteImportLimit limit = loadManagementStore.findActiveLimit(siteId)
                .filter(active -> active.organizationId().equals(org))
                .orElse(null);
        if (limit == null) {
            return List.of();
        }
        return loadManagementStore.listAllocations(siteId, limit.id()).stream()
                .filter(allocation -> allocation.organizationId().equals(org))
                .map(StaticLoadAllocationView::from)
                .toList();
    }

    @QueryMapping
    public Integer siteRemainingImportAmps(
            @Argument String organizationId,
            @Argument String siteId
    ) {
        String org = tenantAuthorizationService.resolveAuthorizedOrganizationId(organizationId);
        tenantAuthorizationService.assertAuthorized(org, Permission.ORG_READ);
        requireCurrentUserId(org);
        return loadManagementStore.findActiveLimit(siteId)
                .filter(limit -> limit.organizationId().equals(org))
                .map(limit -> loadManagementService.remainingAmps(siteId))
                .orElse(null);
    }

    @MutationMapping
    public SiteImportLimitView publishSiteImportLimit(@Argument PublishSiteImportLimitInput input) {
        String org = tenantAuthorizationService.resolveAuthorizedOrganizationId(input.organizationId());
        tenantAuthorizationService.assertAuthorized(org, Permission.ORG_MANAGE);
        requireCurrentUserId(org);
        return SiteImportLimitView.from(loadManagementService.publishImportLimit(
                org,
                input.siteId(),
                requirePositive(input.limitAmps(), "limitAmps"),
                requirePositive(input.phaseCount(), "phaseCount"),
                input.source(),
                input.approvedBy(),
                parseInstant(input.effectiveFrom(), "effectiveFrom")
        ));
    }

    @MutationMapping
    public StaticLoadAllocationView allocateStaticLoad(@Argument AllocateStaticLoadInput input) {
        String org = tenantAuthorizationService.resolveAuthorizedOrganizationId(input.organizationId());
        tenantAuthorizationService.assertAuthorized(org, Permission.ORG_MANAGE);
        requireCurrentUserId(org);
        return StaticLoadAllocationView.from(loadManagementService.allocateStatic(
                org,
                input.siteId(),
                input.stationId(),
                requirePositive(input.evseId(), "evseId"),
                requirePositive(input.allocatedAmps(), "allocatedAmps")
        ));
    }

    private static int requirePositive(Integer value, String name) {
        if (value == null || value <= 0) {
            throw new IllegalArgumentException(name + " must be > 0");
        }
        return value;
    }

    private static Instant parseInstant(String raw, String name) {
        if (raw == null || raw.isBlank()) {
            throw new IllegalArgumentException(name + " is required");
        }
        return Instant.parse(raw.trim());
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
