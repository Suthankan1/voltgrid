package com.voltgrid.station.api.graphql;

import com.voltgrid.station.api.security.SecurityContext;
import com.voltgrid.station.application.accessibility.AccessibilitySurveyService;
import com.voltgrid.station.application.accessibility.AccessibilitySurveyStore;
import com.voltgrid.station.application.security.TenantAccessDeniedException;
import com.voltgrid.station.application.security.TenantAuthorizationService;
import com.voltgrid.station.domain.accessibility.AccessibilityAttributeValue;
import com.voltgrid.station.domain.security.AuthenticatedUser;
import com.voltgrid.station.domain.security.Permission;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.stereotype.Controller;

import java.time.Clock;
import java.time.Instant;
import java.util.List;

/**
 * DRV-11 accessibility survey GraphQL surface.
 * Inference stays DISABLED; UNKNOWN remains distinct from VERIFIED_NO.
 */
@Controller
public class AccessibilitySurveyGraphQlController {

    private final AccessibilitySurveyService accessibilitySurveyService;
    private final AccessibilitySurveyStore accessibilitySurveyStore;
    private final TenantAuthorizationService tenantAuthorizationService;
    private final Clock clock;

    public AccessibilitySurveyGraphQlController(
            AccessibilitySurveyService accessibilitySurveyService,
            AccessibilitySurveyStore accessibilitySurveyStore,
            TenantAuthorizationService tenantAuthorizationService,
            Clock clock
    ) {
        this.accessibilitySurveyService = accessibilitySurveyService;
        this.accessibilitySurveyStore = accessibilitySurveyStore;
        this.tenantAuthorizationService = tenantAuthorizationService;
        this.clock = clock;
    }

    @QueryMapping
    public AccessibilitySurveyStatusView accessibilitySurveyStatus(@Argument String organizationId) {
        String org = tenantAuthorizationService.resolveAuthorizedOrganizationId(organizationId);
        tenantAuthorizationService.assertAuthorized(org, Permission.ORG_READ);
        requireCurrentUserId(org);
        return AccessibilitySurveyStatusView.current();
    }

    @QueryMapping
    public SiteAccessibilitySurveyView siteAccessibilitySurvey(
            @Argument String organizationId,
            @Argument String siteId
    ) {
        String org = tenantAuthorizationService.resolveAuthorizedOrganizationId(organizationId);
        tenantAuthorizationService.assertAuthorized(org, Permission.ORG_READ);
        requireCurrentUserId(org);
        return accessibilitySurveyStore.findActiveBySite(org, siteId)
                .map(survey -> SiteAccessibilitySurveyView.from(survey, clock.instant()))
                .orElse(null);
    }

    @QueryMapping
    public List<SiteAccessibilitySurveyView> verifiedWheelchairAccessibleSites(
            @Argument String organizationId,
            @Argument Boolean includeStale
    ) {
        String org = tenantAuthorizationService.resolveAuthorizedOrganizationId(organizationId);
        tenantAuthorizationService.assertAuthorized(org, Permission.ORG_READ);
        requireCurrentUserId(org);
        Instant now = clock.instant();
        return accessibilitySurveyService
                .filterVerifiedWheelchairAccess(org, Boolean.TRUE.equals(includeStale))
                .stream()
                .map(survey -> SiteAccessibilitySurveyView.from(survey, now))
                .toList();
    }

    @MutationMapping
    public SiteAccessibilitySurveyView recordAccessibilitySurvey(
            @Argument RecordAccessibilitySurveyInput input
    ) {
        String org = tenantAuthorizationService.resolveAuthorizedOrganizationId(input.organizationId());
        tenantAuthorizationService.assertAuthorized(org, Permission.ORG_MANAGE);
        String surveyedBy = requireCurrentUserId(org);
        return SiteAccessibilitySurveyView.from(accessibilitySurveyService.recordSurvey(
                org,
                input.siteId(),
                Instant.parse(input.surveyAt()),
                input.source(),
                surveyedBy,
                parseAttr(input.wheelchairAccess(), "wheelchairAccess"),
                parseAttr(input.accessibleParking(), "accessibleParking"),
                parseAttr(input.connectorReach(), "connectorReach"),
                parseAttr(input.approachPath(), "approachPath"),
                parseAttr(input.lighting(), "lighting"),
                parseAttr(input.assistanceAvailable(), "assistanceAvailable"),
                input.notes()
        ), clock.instant());
    }

    private static AccessibilityAttributeValue parseAttr(String raw, String name) {
        if (raw == null || raw.isBlank()) {
            throw new IllegalArgumentException(name + " is required");
        }
        try {
            return AccessibilityAttributeValue.valueOf(raw.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("Unsupported " + name + ": " + raw);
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
