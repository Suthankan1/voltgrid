package com.voltgrid.station.api.graphql;

import com.voltgrid.station.application.resilience.OfflineResiliencePolicyService;
import com.voltgrid.station.application.security.TenantAuthorizationService;
import com.voltgrid.station.domain.CommandStatus;
import com.voltgrid.station.domain.security.Permission;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.stereotype.Controller;

/**
 * OPS-05 offline / low-connectivity GraphQL surface.
 * ChargerOfflineCapabilityMode and LiveHardwareDispatchMode stay DISABLED.
 */
@Controller
public class OfflineResilienceGraphQlController {

    private final OfflineResiliencePolicyService offlineResiliencePolicyService;
    private final TenantAuthorizationService tenantAuthorizationService;

    public OfflineResilienceGraphQlController(
            OfflineResiliencePolicyService offlineResiliencePolicyService,
            TenantAuthorizationService tenantAuthorizationService
    ) {
        this.offlineResiliencePolicyService = offlineResiliencePolicyService;
        this.tenantAuthorizationService = tenantAuthorizationService;
    }

    @QueryMapping
    public OfflineResilienceStatusView offlineResilienceStatus(@Argument String organizationId) {
        String org = tenantAuthorizationService.resolveAuthorizedOrganizationId(organizationId);
        tenantAuthorizationService.assertAuthorized(org, Permission.ORG_READ);
        return OfflineResilienceStatusView.from(offlineResiliencePolicyService);
    }

    @QueryMapping
    public OfflineDisconnectDispositionView offlineDisconnectDisposition(
            @Argument OfflineDisconnectDispositionInput input
    ) {
        String org = tenantAuthorizationService.resolveAuthorizedOrganizationId(input.organizationId());
        tenantAuthorizationService.assertAuthorized(org, Permission.ORG_READ);
        return OfflineDisconnectDispositionView.from(
                offlineResiliencePolicyService.dispositionForDisconnect(
                        parseCommandStatus(input.commandStatus()),
                        input.transactionId()
                )
        );
    }

    private static CommandStatus parseCommandStatus(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new IllegalArgumentException("commandStatus is required");
        }
        try {
            return CommandStatus.valueOf(raw.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("Unsupported commandStatus: " + raw);
        }
    }
}
