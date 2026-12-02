package com.voltgrid.station.api.graphql;

import com.voltgrid.station.api.security.SecurityContext;
import com.voltgrid.station.application.localization.LocalizationCatalogService;
import com.voltgrid.station.application.security.TenantAccessDeniedException;
import com.voltgrid.station.application.security.TenantAuthorizationService;
import com.voltgrid.station.domain.security.AuthenticatedUser;
import com.voltgrid.station.domain.security.Permission;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.stereotype.Controller;

import java.util.List;

/**
 * DRV-10 localization GraphQL surface.
 * Catalog architecture only; native-speaker review stays UNVERIFIED.
 */
@Controller
public class LocalizationGraphQlController {

    private final LocalizationCatalogService localizationCatalogService;
    private final TenantAuthorizationService tenantAuthorizationService;

    public LocalizationGraphQlController(
            LocalizationCatalogService localizationCatalogService,
            TenantAuthorizationService tenantAuthorizationService
    ) {
        this.localizationCatalogService = localizationCatalogService;
        this.tenantAuthorizationService = tenantAuthorizationService;
    }

    @QueryMapping
    public LocalizationStatusView localizationStatus(@Argument String organizationId) {
        String org = tenantAuthorizationService.resolveAuthorizedOrganizationId(organizationId);
        tenantAuthorizationService.assertAuthorized(org, Permission.ORG_READ);
        requireCurrentUserId(org);
        return new LocalizationStatusView(
                localizationCatalogService.translationReviewStatus(),
                localizationCatalogService.nativeReviewClaimed(),
                localizationCatalogService.defaultLocale(),
                localizationCatalogService.supportedLocales(),
                true
        );
    }

    @QueryMapping
    public List<LocalizationMessageView> localizationCatalog(
            @Argument String organizationId,
            @Argument String locale
    ) {
        String org = tenantAuthorizationService.resolveAuthorizedOrganizationId(organizationId);
        tenantAuthorizationService.assertAuthorized(org, Permission.ORG_READ);
        requireCurrentUserId(org);
        return localizationCatalogService.catalog(locale).stream()
                .map(message -> new LocalizationMessageView(message.key(), message.text(), message.locale()))
                .toList();
    }

    @QueryMapping
    public String resolveLocalizationLocale(
            @Argument String organizationId,
            @Argument String preferredLocale
    ) {
        String org = tenantAuthorizationService.resolveAuthorizedOrganizationId(organizationId);
        tenantAuthorizationService.assertAuthorized(org, Permission.ORG_READ);
        requireCurrentUserId(org);
        return localizationCatalogService.resolveLocale(preferredLocale);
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
