package com.voltgrid.station.api.graphql;

import com.voltgrid.station.api.security.SecurityContext;
import com.voltgrid.station.application.security.TenantAccessDeniedException;
import com.voltgrid.station.application.security.TenantAuthorizationService;
import com.voltgrid.station.application.waitlist.WaitlistService;
import com.voltgrid.station.application.waitlist.WaitlistStore;
import com.voltgrid.station.domain.security.AuthenticatedUser;
import com.voltgrid.station.domain.security.Permission;
import com.voltgrid.station.domain.waitlist.WaitlistEntry;
import com.voltgrid.station.domain.waitlist.WaitlistStatus;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.stereotype.Controller;

import java.util.List;

/**
 * DRV-09 waitlist GraphQL surface.
 * Guaranteed start stays DISABLED; ETA is always labeled uncertain.
 */
@Controller
public class WaitlistGraphQlController {

    private final WaitlistService waitlistService;
    private final WaitlistStore waitlistStore;
    private final TenantAuthorizationService tenantAuthorizationService;

    public WaitlistGraphQlController(
            WaitlistService waitlistService,
            WaitlistStore waitlistStore,
            TenantAuthorizationService tenantAuthorizationService
    ) {
        this.waitlistService = waitlistService;
        this.waitlistStore = waitlistStore;
        this.tenantAuthorizationService = tenantAuthorizationService;
    }

    @QueryMapping
    public WaitlistStatusGateView waitlistStatus(@Argument String organizationId) {
        String org = tenantAuthorizationService.resolveAuthorizedOrganizationId(organizationId);
        tenantAuthorizationService.assertAuthorized(org, Permission.SESSION_READ);
        requireCurrentUserId(org);
        return WaitlistStatusGateView.current();
    }

    @QueryMapping
    public List<WaitlistEntryView> stationWaitlist(
            @Argument String organizationId,
            @Argument String stationId,
            @Argument Integer evseId
    ) {
        String org = tenantAuthorizationService.resolveAuthorizedOrganizationId(organizationId);
        tenantAuthorizationService.assertAuthorized(org, Permission.SESSION_READ);
        String driverId = requireCurrentUserId(org);
        if (evseId == null || evseId <= 0) {
            throw new IllegalArgumentException("evseId must be > 0");
        }
        return waitlistStore.findActive(org, stationId, evseId, driverId).stream()
                .filter(entry -> entry.organizationId().equals(org))
                .filter(entry -> entry.driverSubjectId().equals(driverId))
                .filter(entry -> entry.status() == WaitlistStatus.WAITING
                        || entry.status() == WaitlistStatus.NOTIFIED)
                .map(entry -> WaitlistEntryView.from(entry, waitlistService))
                .toList();
    }

    @QueryMapping
    public WaitlistEntryView waitlistEntry(
            @Argument String organizationId,
            @Argument String entryId
    ) {
        String org = tenantAuthorizationService.resolveAuthorizedOrganizationId(organizationId);
        tenantAuthorizationService.assertAuthorized(org, Permission.SESSION_READ);
        String driverId = requireCurrentUserId(org);
        return waitlistStore.findById(entryId)
                .filter(entry -> entry.organizationId().equals(org))
                .filter(entry -> entry.driverSubjectId().equals(driverId))
                .map(entry -> WaitlistEntryView.from(entry, waitlistService))
                .orElse(null);
    }

    @MutationMapping
    public WaitlistEntryView joinWaitlist(@Argument JoinWaitlistInput input) {
        String org = tenantAuthorizationService.resolveAuthorizedOrganizationId(input.organizationId());
        tenantAuthorizationService.assertAuthorized(org, Permission.DRIVER_COMMAND);
        String driverId = requireCurrentUserId(org);
        if (input.evseId() == null || input.evseId() <= 0) {
            throw new IllegalArgumentException("evseId must be > 0");
        }
        if (input.historicalSessionSamples() == null || input.historicalSessionSamples() < 0) {
            throw new IllegalArgumentException("historicalSessionSamples must be >= 0");
        }
        WaitlistEntry entry = waitlistService.join(
                org,
                driverId,
                input.stationId(),
                input.evseId(),
                input.historicalSessionSamples(),
                input.medianSessionSeconds()
        );
        return WaitlistEntryView.from(entry, waitlistService);
    }

    @MutationMapping
    public WaitlistEntryView cancelWaitlistEntry(@Argument CancelWaitlistEntryInput input) {
        String org = tenantAuthorizationService.resolveAuthorizedOrganizationId(input.organizationId());
        tenantAuthorizationService.assertAuthorized(org, Permission.DRIVER_COMMAND);
        String driverId = requireCurrentUserId(org);
        WaitlistEntry owned = waitlistStore.findById(input.entryId())
                .filter(entry -> entry.organizationId().equals(org))
                .filter(entry -> entry.driverSubjectId().equals(driverId))
                .orElseThrow(() -> TenantAccessDeniedException.of(
                        "Waitlist entry not found or not owned",
                        "ACCESS_DENIED",
                        org,
                        "WAITLIST_ENTRY",
                        input.entryId(),
                        Permission.DRIVER_COMMAND.name()
                ));
        return WaitlistEntryView.from(waitlistService.cancel(owned.id(), driverId), waitlistService);
    }

    private static String requireCurrentUserId(String organizationId) {
        AuthenticatedUser user = SecurityContext.get();
        if (user == null || user.userId() == null || user.userId().isBlank()) {
            throw TenantAccessDeniedException.of(
                    "Authenticated driver required",
                    "ACCESS_DENIED",
                    organizationId,
                    "ORGANIZATION",
                    organizationId,
                    Permission.SESSION_READ.name()
            );
        }
        return user.userId();
    }
}
