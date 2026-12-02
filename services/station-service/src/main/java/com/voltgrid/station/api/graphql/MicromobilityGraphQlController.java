package com.voltgrid.station.api.graphql;

import com.voltgrid.station.api.security.SecurityContext;
import com.voltgrid.station.application.micromobility.MicromobilityService;
import com.voltgrid.station.application.micromobility.MicromobilityStore;
import com.voltgrid.station.application.security.TenantAccessDeniedException;
import com.voltgrid.station.application.security.TenantAuthorizationService;
import com.voltgrid.station.domain.micromobility.MicromobilityVehicleClass;
import com.voltgrid.station.domain.micromobility.MicromobilityVehicleProfile;
import com.voltgrid.station.domain.security.AuthenticatedUser;
import com.voltgrid.station.domain.security.Permission;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.stereotype.Controller;

import java.time.Instant;
import java.util.List;

/**
 * MIC-01 micromobility GraphQL surface.
 * Battery swap stays DISABLED; profiles/capabilities and compatibility only.
 */
@Controller
public class MicromobilityGraphQlController {

    private final MicromobilityService micromobilityService;
    private final MicromobilityStore micromobilityStore;
    private final TenantAuthorizationService tenantAuthorizationService;

    public MicromobilityGraphQlController(
            MicromobilityService micromobilityService,
            MicromobilityStore micromobilityStore,
            TenantAuthorizationService tenantAuthorizationService
    ) {
        this.micromobilityService = micromobilityService;
        this.micromobilityStore = micromobilityStore;
        this.tenantAuthorizationService = tenantAuthorizationService;
    }

    @QueryMapping
    public MicromobilityStatusView micromobilityStatus(@Argument String organizationId) {
        String org = tenantAuthorizationService.resolveAuthorizedOrganizationId(organizationId);
        tenantAuthorizationService.assertAuthorized(org, Permission.ORG_READ);
        requireCurrentUserId(org);
        return MicromobilityStatusView.current();
    }

    @QueryMapping
    public MicromobilityVehicleProfileView micromobilityVehicleProfile(
            @Argument String organizationId,
            @Argument String profileId
    ) {
        String org = tenantAuthorizationService.resolveAuthorizedOrganizationId(organizationId);
        tenantAuthorizationService.assertAuthorized(org, Permission.ORG_READ);
        requireCurrentUserId(org);
        return micromobilityStore.findProfile(profileId)
                .filter(profile -> profile.organizationId().equals(org))
                .map(MicromobilityVehicleProfileView::from)
                .orElse(null);
    }

    @QueryMapping
    public List<MicromobilityEvseCapabilityView> micromobilityEvseCapabilities(
            @Argument String organizationId,
            @Argument String stationId,
            @Argument Integer evseId
    ) {
        String org = tenantAuthorizationService.resolveAuthorizedOrganizationId(organizationId);
        tenantAuthorizationService.assertAuthorized(org, Permission.ORG_READ);
        requireCurrentUserId(org);
        return micromobilityStore.listCapabilities(stationId, requirePositive(evseId, "evseId")).stream()
                .filter(capability -> capability.organizationId().equals(org))
                .map(MicromobilityEvseCapabilityView::from)
                .toList();
    }

    @QueryMapping
    public MicromobilityCompatibilityView micromobilityCompatibility(
            @Argument String organizationId,
            @Argument String profileId,
            @Argument String stationId,
            @Argument Integer evseId
    ) {
        String org = tenantAuthorizationService.resolveAuthorizedOrganizationId(organizationId);
        tenantAuthorizationService.assertAuthorized(org, Permission.ORG_READ);
        requireCurrentUserId(org);
        MicromobilityVehicleProfile profile = micromobilityStore.findProfile(profileId)
                .filter(p -> p.organizationId().equals(org))
                .orElseThrow(() -> new IllegalArgumentException("Micromobility profile not found"));
        return MicromobilityCompatibilityView.from(
                micromobilityService.evaluate(profile, stationId, requirePositive(evseId, "evseId"))
        );
    }

    @MutationMapping
    public MicromobilityVehicleProfileView registerMicromobilityVehicleProfile(
            @Argument RegisterMicromobilityVehicleProfileInput input
    ) {
        String org = tenantAuthorizationService.resolveAuthorizedOrganizationId(input.organizationId());
        tenantAuthorizationService.assertAuthorized(org, Permission.ORG_MANAGE);
        requireCurrentUserId(org);
        return MicromobilityVehicleProfileView.from(micromobilityService.registerProfile(
                org,
                input.driverSubjectId(),
                parseVehicleClass(input.vehicleClass()),
                input.connectorType(),
                input.batteryCapacityWh(),
                input.maxChargeAmps()
        ));
    }

    @MutationMapping
    public MicromobilityEvseCapabilityView registerMicromobilityEvseCapability(
            @Argument RegisterMicromobilityEvseCapabilityInput input
    ) {
        String org = tenantAuthorizationService.resolveAuthorizedOrganizationId(input.organizationId());
        tenantAuthorizationService.assertAuthorized(org, Permission.ORG_MANAGE);
        requireCurrentUserId(org);
        Instant verifiedAt = input.verifiedAt() == null || input.verifiedAt().isBlank()
                ? null
                : Instant.parse(input.verifiedAt().trim());
        boolean supportsCharging = input.supportsCharging() == null || Boolean.TRUE.equals(input.supportsCharging());
        return MicromobilityEvseCapabilityView.from(micromobilityService.registerCapability(
                org,
                input.stationId(),
                requirePositive(input.evseId(), "evseId"),
                parseVehicleClass(input.supportedVehicleClass()),
                input.connectorType(),
                supportsCharging,
                input.capabilitySource(),
                verifiedAt
        ));
    }

    private static MicromobilityVehicleClass parseVehicleClass(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new IllegalArgumentException("vehicleClass is required");
        }
        try {
            return MicromobilityVehicleClass.valueOf(raw.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("Unsupported micromobility vehicle class: " + raw);
        }
    }

    private static int requirePositive(Integer value, String name) {
        if (value == null || value <= 0) {
            throw new IllegalArgumentException(name + " must be > 0");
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
