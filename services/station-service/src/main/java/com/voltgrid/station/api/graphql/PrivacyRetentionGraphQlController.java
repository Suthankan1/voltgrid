package com.voltgrid.station.api.graphql;

import com.voltgrid.station.api.security.SecurityContext;
import com.voltgrid.station.application.StationDataRetentionService;
import com.voltgrid.station.application.security.TenantAccessDeniedException;
import com.voltgrid.station.application.security.TenantAuthorizationService;
import com.voltgrid.station.domain.security.AuthenticatedUser;
import com.voltgrid.station.domain.security.Permission;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.stereotype.Controller;

import java.time.Duration;

/**
 * ADM-02 privacy / retention GraphQL surface.
 * Dry-run counts only; destructive personal-data purge stays DISABLED.
 */
@Controller
public class PrivacyRetentionGraphQlController {

    private final StationDataRetentionService stationDataRetentionService;
    private final TenantAuthorizationService tenantAuthorizationService;

    public PrivacyRetentionGraphQlController(
            StationDataRetentionService stationDataRetentionService,
            TenantAuthorizationService tenantAuthorizationService
    ) {
        this.stationDataRetentionService = stationDataRetentionService;
        this.tenantAuthorizationService = tenantAuthorizationService;
    }

    @QueryMapping
    public PrivacyRetentionStatusView privacyRetentionStatus(@Argument String organizationId) {
        String org = tenantAuthorizationService.resolveAuthorizedOrganizationId(organizationId);
        tenantAuthorizationService.assertAuthorized(org, Permission.AUDIT_READ);
        requireCurrentUserId(org);
        return PrivacyRetentionStatusView.current();
    }

    @QueryMapping
    public PrivacyRetentionDryRunView dryRunPublishedOutboxRetention(
            @Argument String organizationId,
            @Argument Integer retentionWindowHours
    ) {
        String org = tenantAuthorizationService.resolveAuthorizedOrganizationId(organizationId);
        tenantAuthorizationService.assertAuthorized(org, Permission.AUDIT_READ);
        requireCurrentUserId(org);
        if (retentionWindowHours == null || retentionWindowHours <= 0) {
            throw new IllegalArgumentException("retentionWindowHours must be > 0");
        }
        long candidates = stationDataRetentionService.dryRunPublishedOutboxEvents(
                Duration.ofHours(retentionWindowHours.longValue())
        );
        return new PrivacyRetentionDryRunView(
                org,
                "PUBLISHED_OUTBOX_EVENTS",
                retentionWindowHours,
                candidates,
                false,
                "Count-only dry-run; destructive personal-data purge stays DISABLED"
        );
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
                    Permission.AUDIT_READ.name()
            );
        }
        return user.userId();
    }
}
