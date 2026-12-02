package com.voltgrid.station.api.graphql;

import com.voltgrid.station.api.security.SecurityContext;
import com.voltgrid.station.application.command.ConnectorCommandCapabilityGate;
import com.voltgrid.station.application.command.UnsupportedStationCommandException;
import com.voltgrid.station.application.security.TenantAccessDeniedException;
import com.voltgrid.station.application.security.TenantAuthorizationService;
import com.voltgrid.station.domain.security.AuthenticatedUser;
import com.voltgrid.station.domain.security.Permission;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.stereotype.Controller;

/**
 * OPS-01 remote-command capability GraphQL surface.
 * Start/stop stay capability-gated; unlock/reset/firmware stay DISABLED.
 * CommercialActivationGate remains unwired.
 */
@Controller
public class RemoteCommandCapabilityGraphQlController {

    private final ConnectorCommandCapabilityGate capabilityGate;
    private final TenantAuthorizationService tenantAuthorizationService;

    public RemoteCommandCapabilityGraphQlController(
            ConnectorCommandCapabilityGate capabilityGate,
            TenantAuthorizationService tenantAuthorizationService
    ) {
        this.capabilityGate = capabilityGate;
        this.tenantAuthorizationService = tenantAuthorizationService;
    }

    @QueryMapping
    public RemoteCommandCapabilityStatusView remoteCommandCapabilityStatus(@Argument String organizationId) {
        String org = tenantAuthorizationService.resolveAuthorizedOrganizationId(organizationId);
        tenantAuthorizationService.assertAuthorized(org, Permission.STATION_READ);
        requireCurrentUserId(org);
        return RemoteCommandCapabilityStatusView.current();
    }

    @QueryMapping
    public RemoteCommandCapabilityEvaluationView evaluateRemoteStartCapability(
            @Argument String organizationId,
            @Argument String stationId,
            @Argument Integer evseId
    ) {
        String org = tenantAuthorizationService.resolveAuthorizedOrganizationId(organizationId);
        tenantAuthorizationService.assertAuthorized(org, Permission.STATION_READ);
        requireCurrentUserId(org);
        if (stationId == null || stationId.isBlank()) {
            throw new IllegalArgumentException("stationId must not be blank");
        }
        try {
            capabilityGate.assertAllowed(
                    stationId,
                    evseId,
                    ConnectorCommandCapabilityGate.ACTION_REQUEST_START
            );
            return new RemoteCommandCapabilityEvaluationView(
                    true,
                    "ALLOWED",
                    "Verified connector allow-list enables RequestStartTransaction",
                    false
            );
        } catch (UnsupportedStationCommandException error) {
            return new RemoteCommandCapabilityEvaluationView(
                    false,
                    "CAPABILITY_DENIED",
                    error.getMessage(),
                    false
            );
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
                    Permission.STATION_READ.name()
            );
        }
        return user.userId();
    }
}
