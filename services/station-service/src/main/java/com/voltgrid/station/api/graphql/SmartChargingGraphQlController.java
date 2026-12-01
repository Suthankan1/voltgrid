package com.voltgrid.station.api.graphql;

import com.voltgrid.station.api.security.SecurityContext;
import com.voltgrid.station.application.load.SmartChargingService;
import com.voltgrid.station.application.load.SmartChargingStore;
import com.voltgrid.station.application.security.TenantAccessDeniedException;
import com.voltgrid.station.application.security.TenantAuthorizationService;
import com.voltgrid.station.domain.load.SmartChargingSchedule;
import com.voltgrid.station.domain.security.AuthenticatedUser;
import com.voltgrid.station.domain.security.Permission;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.stereotype.Controller;

import java.time.Instant;
import java.util.List;

/**
 * ENR-02 smart charging GraphQL surface.
 * Live SetChargingProfile dispatch stays DISABLED; schedule planning only.
 */
@Controller
public class SmartChargingGraphQlController {

    private final SmartChargingService smartChargingService;
    private final SmartChargingStore smartChargingStore;
    private final TenantAuthorizationService tenantAuthorizationService;

    public SmartChargingGraphQlController(
            SmartChargingService smartChargingService,
            SmartChargingStore smartChargingStore,
            TenantAuthorizationService tenantAuthorizationService
    ) {
        this.smartChargingService = smartChargingService;
        this.smartChargingStore = smartChargingStore;
        this.tenantAuthorizationService = tenantAuthorizationService;
    }

    @QueryMapping
    public SmartChargingStatusView smartChargingStatus(@Argument String organizationId) {
        String org = tenantAuthorizationService.resolveAuthorizedOrganizationId(organizationId);
        tenantAuthorizationService.assertAuthorized(org, Permission.ORG_READ);
        requireCurrentUserId(org);
        return SmartChargingStatusView.current();
    }

    @QueryMapping
    public SmartChargingScheduleView smartChargingSchedule(
            @Argument String organizationId,
            @Argument String scheduleId
    ) {
        String org = tenantAuthorizationService.resolveAuthorizedOrganizationId(organizationId);
        tenantAuthorizationService.assertAuthorized(org, Permission.ORG_READ);
        requireCurrentUserId(org);
        return smartChargingStore.findById(scheduleId)
                .filter(schedule -> schedule.organizationId().equals(org))
                .map(SmartChargingScheduleView::from)
                .orElse(null);
    }

    @QueryMapping
    public List<SmartChargingScheduleView> smartChargingSchedulesBySite(
            @Argument String organizationId,
            @Argument String siteId
    ) {
        String org = tenantAuthorizationService.resolveAuthorizedOrganizationId(organizationId);
        tenantAuthorizationService.assertAuthorized(org, Permission.ORG_READ);
        requireCurrentUserId(org);
        return smartChargingStore.listBySite(siteId).stream()
                .filter(schedule -> schedule.organizationId().equals(org))
                .map(SmartChargingScheduleView::from)
                .toList();
    }

    @MutationMapping
    public SmartChargingScheduleView planSmartChargingSchedule(
            @Argument PlanSmartChargingScheduleInput input
    ) {
        String org = tenantAuthorizationService.resolveAuthorizedOrganizationId(input.organizationId());
        tenantAuthorizationService.assertAuthorized(org, Permission.ORG_MANAGE);
        requireCurrentUserId(org);
        boolean socKnown = Boolean.TRUE.equals(input.socKnown());
        return SmartChargingScheduleView.from(smartChargingService.plan(
                org,
                input.siteId(),
                input.stationId(),
                requirePositive(input.evseId(), "evseId"),
                input.vehicleId(),
                parseInstant(input.departureAt(), "departureAt"),
                requirePositive(input.energyNeedWh(), "energyNeedWh"),
                requirePositive(input.siteLimitAmps(), "siteLimitAmps"),
                requirePositive(input.requestedAmps(), "requestedAmps"),
                socKnown
        ));
    }

    @MutationMapping
    public SmartChargingScheduleView overrideSmartChargingSchedule(
            @Argument OverrideSmartChargingScheduleInput input
    ) {
        String org = tenantAuthorizationService.resolveAuthorizedOrganizationId(input.organizationId());
        tenantAuthorizationService.assertAuthorized(org, Permission.ORG_MANAGE);
        requireCurrentUserId(org);
        SmartChargingSchedule current = smartChargingStore.findById(input.scheduleId())
                .filter(schedule -> schedule.organizationId().equals(org))
                .orElseThrow(() -> new IllegalArgumentException("Schedule not found"));
        return SmartChargingScheduleView.from(smartChargingService.overrideWithinLimit(
                current.id(),
                requirePositive(input.newAmps(), "newAmps")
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
