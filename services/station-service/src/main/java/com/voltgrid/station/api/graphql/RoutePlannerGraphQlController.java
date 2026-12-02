package com.voltgrid.station.api.graphql;

import com.voltgrid.station.api.security.SecurityContext;
import com.voltgrid.station.application.routing.RoutePlannerService;
import com.voltgrid.station.application.routing.RoutePlannerStore;
import com.voltgrid.station.application.security.TenantAccessDeniedException;
import com.voltgrid.station.application.security.TenantAuthorizationService;
import com.voltgrid.station.domain.routing.RouteStopFreshness;
import com.voltgrid.station.domain.security.AuthenticatedUser;
import com.voltgrid.station.domain.security.Permission;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.stereotype.Controller;

import java.math.BigDecimal;

/**
 * DRV-07 route planner GraphQL surface.
 * Licensed provider stays DISABLED; SoC and availability are never guaranteed.
 */
@Controller
public class RoutePlannerGraphQlController {

    private final RoutePlannerService routePlannerService;
    private final RoutePlannerStore routePlannerStore;
    private final TenantAuthorizationService tenantAuthorizationService;

    public RoutePlannerGraphQlController(
            RoutePlannerService routePlannerService,
            RoutePlannerStore routePlannerStore,
            TenantAuthorizationService tenantAuthorizationService
    ) {
        this.routePlannerService = routePlannerService;
        this.routePlannerStore = routePlannerStore;
        this.tenantAuthorizationService = tenantAuthorizationService;
    }

    @QueryMapping
    public RoutePlannerStatusView routePlannerStatus(@Argument String organizationId) {
        String org = tenantAuthorizationService.resolveAuthorizedOrganizationId(organizationId);
        tenantAuthorizationService.assertAuthorized(org, Permission.SESSION_READ);
        requireCurrentUserId(org, Permission.SESSION_READ);
        return RoutePlannerStatusView.current();
    }

    @QueryMapping
    public RoutePlanView routePlan(
            @Argument String organizationId,
            @Argument String planId
    ) {
        String org = tenantAuthorizationService.resolveAuthorizedOrganizationId(organizationId);
        tenantAuthorizationService.assertAuthorized(org, Permission.SESSION_READ);
        String driverId = requireCurrentUserId(org, Permission.SESSION_READ);
        return routePlannerStore.findById(planId)
                .filter(plan -> plan.organizationId().equals(org))
                .filter(plan -> plan.driverSubjectId().equals(driverId))
                .map(plan -> RoutePlanView.from(plan, routePlannerService))
                .orElse(null);
    }

    @MutationMapping
    public RoutePlanView planRoute(@Argument PlanRouteInput input) {
        String org = tenantAuthorizationService.resolveAuthorizedOrganizationId(input.organizationId());
        tenantAuthorizationService.assertAuthorized(org, Permission.DRIVER_COMMAND);
        String driverId = requireCurrentUserId(org, Permission.DRIVER_COMMAND);
        return RoutePlanView.from(routePlannerService.plan(
                org,
                driverId,
                parseDecimal(input.originLat(), "originLat"),
                parseDecimal(input.originLon(), "originLon"),
                parseDecimal(input.destLat(), "destLat"),
                parseDecimal(input.destLon(), "destLon"),
                input.vehicleId(),
                input.connectorType(),
                Boolean.TRUE.equals(input.locationConsent()),
                Boolean.TRUE.equals(input.connectorCompatible()),
                Boolean.TRUE.equals(input.coverageAvailable()),
                parseFreshness(input.candidateFreshness())
        ), routePlannerService);
    }

    private static RouteStopFreshness parseFreshness(String raw) {
        if (raw == null || raw.isBlank()) {
            return RouteStopFreshness.UNKNOWN;
        }
        try {
            return RouteStopFreshness.valueOf(raw.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("Unsupported candidateFreshness: " + raw);
        }
    }

    private static BigDecimal parseDecimal(String raw, String name) {
        if (raw == null || raw.isBlank()) {
            throw new IllegalArgumentException(name + " is required");
        }
        try {
            return new BigDecimal(raw.trim());
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException(name + " must be a decimal string");
        }
    }

    private static String requireCurrentUserId(String organizationId, Permission permission) {
        AuthenticatedUser user = SecurityContext.get();
        if (user == null || user.userId() == null || user.userId().isBlank()) {
            throw TenantAccessDeniedException.of(
                    "Authenticated driver required",
                    "ACCESS_DENIED",
                    organizationId,
                    "ORGANIZATION",
                    organizationId,
                    permission.name()
            );
        }
        return user.userId();
    }
}
