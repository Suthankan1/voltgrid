package com.voltgrid.station.api.graphql;

import com.voltgrid.station.api.security.SecurityContext;
import com.voltgrid.station.application.security.TenantAccessDeniedException;
import com.voltgrid.station.application.security.TenantAuthorizationService;
import com.voltgrid.station.application.vehicle.DriverVehicleService;
import com.voltgrid.station.application.vehicle.EvseCompatibilityService;
import com.voltgrid.station.domain.evse.ConnectorCapability;
import com.voltgrid.station.domain.evse.ConnectorPowerType;
import com.voltgrid.station.domain.security.AuthenticatedUser;
import com.voltgrid.station.domain.security.Permission;
import com.voltgrid.station.domain.vehicle.DriverVehicle;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.stereotype.Controller;

import java.util.List;

/**
 * DRV-03 driver vehicle GraphQL surface.
 * Catalogue mode stays UNVERIFIED_ONLY; no charge curve / arrival range claims.
 */
@Controller
public class DriverVehicleGraphQlController {

    private final DriverVehicleService driverVehicleService;
    private final EvseCompatibilityService compatibilityService;
    private final TenantAuthorizationService tenantAuthorizationService;

    public DriverVehicleGraphQlController(
            DriverVehicleService driverVehicleService,
            EvseCompatibilityService compatibilityService,
            TenantAuthorizationService tenantAuthorizationService
    ) {
        this.driverVehicleService = driverVehicleService;
        this.compatibilityService = compatibilityService;
        this.tenantAuthorizationService = tenantAuthorizationService;
    }

    @QueryMapping
    public VehicleCatalogueStatusView vehicleCatalogueStatus(@Argument String organizationId) {
        String org = tenantAuthorizationService.resolveAuthorizedOrganizationId(organizationId);
        tenantAuthorizationService.assertAuthorized(org, Permission.DRIVER_COMMAND);
        requireCurrentUserId(org);
        return VehicleCatalogueStatusView.current();
    }

    @QueryMapping
    public List<DriverVehicleView> driverVehicles(@Argument String organizationId) {
        String org = tenantAuthorizationService.resolveAuthorizedOrganizationId(organizationId);
        tenantAuthorizationService.assertAuthorized(org, Permission.DRIVER_COMMAND);
        String driverId = requireCurrentUserId(org);
        return driverVehicleService.listActive(org, driverId).stream()
                .map(DriverVehicleView::from)
                .toList();
    }

    @QueryMapping
    public EvseCompatibilityResultView evaluateEvseCompatibility(
            @Argument EvaluateEvseCompatibilityInput input
    ) {
        String org = tenantAuthorizationService.resolveAuthorizedOrganizationId(input.organizationId());
        tenantAuthorizationService.assertAuthorized(org, Permission.DRIVER_COMMAND);
        String driverId = requireCurrentUserId(org);
        DriverVehicle vehicle = driverVehicleService.getOwnedActive(input.vehicleId(), org, driverId);
        ConnectorCapability evse = new ConnectorCapability(
                blankToNull(input.evseConnectorStandard()),
                parsePowerTypeOrNull(input.evsePowerType()),
                null,
                null,
                null
        );
        return EvseCompatibilityResultView.from(compatibilityService.evaluate(vehicle, evse));
    }

    @MutationMapping
    public DriverVehicleView createDriverVehicle(@Argument CreateDriverVehicleInput input) {
        String org = tenantAuthorizationService.resolveAuthorizedOrganizationId(input.organizationId());
        tenantAuthorizationService.assertAuthorized(org, Permission.DRIVER_COMMAND);
        String driverId = requireCurrentUserId(org);
        boolean makeDefault = Boolean.TRUE.equals(input.makeDefault());
        return DriverVehicleView.from(driverVehicleService.createUserDeclared(
                org,
                driverId,
                input.displayName(),
                input.connectorStandard(),
                parsePowerTypeOrNull(input.powerType()),
                makeDefault
        ));
    }

    @MutationMapping
    public DriverVehicleView setDefaultDriverVehicle(@Argument DriverVehicleIdInput input) {
        String org = tenantAuthorizationService.resolveAuthorizedOrganizationId(input.organizationId());
        tenantAuthorizationService.assertAuthorized(org, Permission.DRIVER_COMMAND);
        String driverId = requireCurrentUserId(org);
        return DriverVehicleView.from(
                driverVehicleService.setDefault(input.vehicleId(), org, driverId)
        );
    }

    @MutationMapping
    public DriverVehicleView softDeleteDriverVehicle(@Argument DriverVehicleIdInput input) {
        String org = tenantAuthorizationService.resolveAuthorizedOrganizationId(input.organizationId());
        tenantAuthorizationService.assertAuthorized(org, Permission.DRIVER_COMMAND);
        String driverId = requireCurrentUserId(org);
        return DriverVehicleView.from(
                driverVehicleService.softDelete(input.vehicleId(), org, driverId)
        );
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
                    Permission.DRIVER_COMMAND.name()
            );
        }
        return user.userId();
    }

    private static ConnectorPowerType parsePowerTypeOrNull(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            return ConnectorPowerType.valueOf(raw.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("Unsupported powerType: " + raw);
        }
    }

    private static String blankToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
