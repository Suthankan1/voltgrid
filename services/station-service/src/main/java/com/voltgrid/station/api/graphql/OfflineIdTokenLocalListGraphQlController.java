package com.voltgrid.station.api.graphql;

import com.voltgrid.station.application.auth.OfflineIdTokenLocalListPolicyService;
import com.voltgrid.station.application.security.TenantAuthorizationService;
import com.voltgrid.station.domain.security.Permission;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.stereotype.Controller;

/**
 * AUTH-02 offline idToken / local-list GraphQL surface.
 * OfflineLocalListMode stays DISABLED; SendLocalList is not claimed live.
 */
@Controller
public class OfflineIdTokenLocalListGraphQlController {

    private final OfflineIdTokenLocalListPolicyService offlineIdTokenLocalListPolicyService;
    private final TenantAuthorizationService tenantAuthorizationService;

    public OfflineIdTokenLocalListGraphQlController(
            OfflineIdTokenLocalListPolicyService offlineIdTokenLocalListPolicyService,
            TenantAuthorizationService tenantAuthorizationService
    ) {
        this.offlineIdTokenLocalListPolicyService = offlineIdTokenLocalListPolicyService;
        this.tenantAuthorizationService = tenantAuthorizationService;
    }

    @QueryMapping
    public OfflineIdTokenLocalListStatusView offlineIdTokenLocalListStatus(
            @Argument String organizationId
    ) {
        String org = tenantAuthorizationService.resolveAuthorizedOrganizationId(organizationId);
        tenantAuthorizationService.assertAuthorized(org, Permission.ORG_READ);
        return OfflineIdTokenLocalListStatusView.from(offlineIdTokenLocalListPolicyService);
    }
}
