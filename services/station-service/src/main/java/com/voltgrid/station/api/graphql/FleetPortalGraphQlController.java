package com.voltgrid.station.api.graphql;

import com.voltgrid.station.application.fleet.FleetPortalService;
import com.voltgrid.station.application.security.TenantAuthorizationService;
import com.voltgrid.station.domain.security.Permission;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.stereotype.Controller;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/**
 * FLT-01 fleet portal GraphQL surface.
 * Finance stays DISABLED; MISSING/STALE readiness never invents SoC claims.
 */
@Controller
public class FleetPortalGraphQlController {

    private final FleetPortalService fleetPortalService;
    private final TenantAuthorizationService tenantAuthorizationService;

    public FleetPortalGraphQlController(
            FleetPortalService fleetPortalService,
            TenantAuthorizationService tenantAuthorizationService
    ) {
        this.fleetPortalService = fleetPortalService;
        this.tenantAuthorizationService = tenantAuthorizationService;
    }

    @QueryMapping
    public FleetPortalStatusView fleetPortalStatus(@Argument String organizationId) {
        String org = tenantAuthorizationService.resolveAuthorizedOrganizationId(organizationId);
        tenantAuthorizationService.assertAuthorized(org, Permission.ORG_READ);
        return FleetPortalStatusView.current();
    }

    @QueryMapping
    public List<FleetView> fleets(@Argument String organizationId) {
        String org = tenantAuthorizationService.resolveAuthorizedOrganizationId(organizationId);
        tenantAuthorizationService.assertAuthorized(org, Permission.ORG_READ);
        return fleetPortalService.listFleets(org).stream().map(FleetView::from).toList();
    }

    @QueryMapping
    public List<FleetVehicleAssignmentView> fleetAssignmentHistory(
            @Argument String organizationId,
            @Argument String fleetId
    ) {
        String org = tenantAuthorizationService.resolveAuthorizedOrganizationId(organizationId);
        tenantAuthorizationService.assertAuthorized(org, Permission.ORG_READ);
        return fleetPortalService.assignmentHistory(org, fleetId).stream()
                .map(FleetVehicleAssignmentView::from)
                .toList();
    }

    @QueryMapping
    public VehicleReadinessSnapshotView fleetVehicleReadiness(
            @Argument FleetVehicleReadinessInput input
    ) {
        String org = tenantAuthorizationService.resolveAuthorizedOrganizationId(input.organizationId());
        tenantAuthorizationService.assertAuthorized(org, Permission.ORG_READ);
        FleetPortalService.TelemetrySample telemetry = null;
        if (input.stateOfChargePercent() != null || (input.observedAt() != null && !input.observedAt().isBlank())) {
            Instant observedAt = parseInstantOrNull(input.observedAt());
            BigDecimal soc = input.stateOfChargePercent() == null
                    ? null
                    : BigDecimal.valueOf(input.stateOfChargePercent());
            telemetry = new FleetPortalService.TelemetrySample(soc, observedAt);
        }
        return VehicleReadinessSnapshotView.from(
                fleetPortalService.readiness(org, input.fleetId(), input.vehicleId(), telemetry)
        );
    }

    @QueryMapping
    public FleetFinanceView fleetFinanceView(
            @Argument String organizationId,
            @Argument String fleetId
    ) {
        String org = tenantAuthorizationService.resolveAuthorizedOrganizationId(organizationId);
        tenantAuthorizationService.assertAuthorized(org, Permission.ORG_READ);
        // Throws FleetFinanceDisabledException while DISABLED.
        fleetPortalService.financeView(org, fleetId);
        return new FleetFinanceView(FleetPortalService.FINANCE_VIEW_MODE.name(), false);
    }

    @MutationMapping
    public FleetView createFleet(@Argument CreateFleetInput input) {
        String org = tenantAuthorizationService.resolveAuthorizedOrganizationId(input.organizationId());
        tenantAuthorizationService.assertAuthorized(org, Permission.ORG_MANAGE);
        return FleetView.from(fleetPortalService.createFleet(org, input.name()));
    }

    @MutationMapping
    public FleetVehicleAssignmentView assignFleetVehicle(@Argument AssignFleetVehicleInput input) {
        String org = tenantAuthorizationService.resolveAuthorizedOrganizationId(input.organizationId());
        tenantAuthorizationService.assertAuthorized(org, Permission.ORG_MANAGE);
        return FleetVehicleAssignmentView.from(fleetPortalService.assignVehicle(
                org,
                input.fleetId(),
                input.vehicleId(),
                input.driverSubjectId(),
                input.depotId()
        ));
    }

    private static Instant parseInstantOrNull(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            return Instant.parse(raw.trim());
        } catch (Exception ex) {
            throw new IllegalArgumentException("observedAt must be an ISO-8601 instant");
        }
    }
}
