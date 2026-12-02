package com.voltgrid.station.api.graphql;

import com.voltgrid.station.api.security.SecurityContext;
import com.voltgrid.station.application.load.V2gService;
import com.voltgrid.station.application.load.V2gStore;
import com.voltgrid.station.application.security.TenantAccessDeniedException;
import com.voltgrid.station.application.security.TenantAuthorizationService;
import com.voltgrid.station.domain.security.AuthenticatedUser;
import com.voltgrid.station.domain.security.Permission;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.stereotype.Controller;

import java.util.List;

/**
 * ENR-04 V2G / demand-response GraphQL surface.
 * Grid export and live bidirectional dispatch stay DISABLED; opt-in/compatibility recording only.
 */
@Controller
public class V2gGraphQlController {

    private final V2gService v2gService;
    private final V2gStore v2gStore;
    private final TenantAuthorizationService tenantAuthorizationService;

    public V2gGraphQlController(
            V2gService v2gService,
            V2gStore v2gStore,
            TenantAuthorizationService tenantAuthorizationService
    ) {
        this.v2gService = v2gService;
        this.v2gStore = v2gStore;
        this.tenantAuthorizationService = tenantAuthorizationService;
    }

    @QueryMapping
    public V2gStatusView v2gStatus(@Argument String organizationId) {
        String org = tenantAuthorizationService.resolveAuthorizedOrganizationId(organizationId);
        tenantAuthorizationService.assertAuthorized(org, Permission.ORG_READ);
        requireCurrentUserId(org);
        return V2gStatusView.current();
    }

    @QueryMapping
    public V2gProgramEnrollmentView v2gProgramEnrollment(
            @Argument String organizationId,
            @Argument String enrollmentId
    ) {
        String org = tenantAuthorizationService.resolveAuthorizedOrganizationId(organizationId);
        tenantAuthorizationService.assertAuthorized(org, Permission.ORG_READ);
        requireCurrentUserId(org);
        return v2gStore.findById(enrollmentId)
                .filter(enrollment -> enrollment.organizationId().equals(org))
                .map(V2gProgramEnrollmentView::from)
                .orElse(null);
    }

    @QueryMapping
    public List<V2gProgramEnrollmentView> v2gProgramEnrollmentsBySite(
            @Argument String organizationId,
            @Argument String siteId
    ) {
        String org = tenantAuthorizationService.resolveAuthorizedOrganizationId(organizationId);
        tenantAuthorizationService.assertAuthorized(org, Permission.ORG_READ);
        requireCurrentUserId(org);
        return v2gStore.listBySite(siteId).stream()
                .filter(enrollment -> enrollment.organizationId().equals(org))
                .map(V2gProgramEnrollmentView::from)
                .toList();
    }

    @MutationMapping
    public V2gProgramEnrollmentView enrollV2gProgram(@Argument EnrollV2gProgramInput input) {
        String org = tenantAuthorizationService.resolveAuthorizedOrganizationId(input.organizationId());
        tenantAuthorizationService.assertAuthorized(org, Permission.ORG_MANAGE);
        requireCurrentUserId(org);
        return V2gProgramEnrollmentView.from(v2gService.enroll(
                org,
                input.siteId(),
                input.stationId(),
                requirePositive(input.evseId(), "evseId"),
                input.vehicleId(),
                input.utilityProgramId(),
                Boolean.TRUE.equals(input.vehicleCompatible()),
                Boolean.TRUE.equals(input.evseCompatible()),
                Boolean.TRUE.equals(input.protocolSupportsBidirectional()),
                Boolean.TRUE.equals(input.driverOptIn()),
                requireNonNegative(input.exportLimitWatts(), "exportLimitWatts"),
                requireNonNegative(input.requestedExportWatts(), "requestedExportWatts")
        ));
    }

    private static int requirePositive(Integer value, String name) {
        if (value == null || value <= 0) {
            throw new IllegalArgumentException(name + " must be > 0");
        }
        return value;
    }

    private static int requireNonNegative(Integer value, String name) {
        if (value == null || value < 0) {
            throw new IllegalArgumentException(name + " must be >= 0");
        }
        return value;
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
