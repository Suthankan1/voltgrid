package com.voltgrid.station.api.graphql;

import com.voltgrid.station.application.freshness.ConnectorStatusFreshnessEvaluator;
import com.voltgrid.station.application.security.TenantAuthorizationService;
import com.voltgrid.station.domain.security.Permission;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.stereotype.Controller;

/**
 * CORE-04 freshness policy GraphQL surface.
 * Does not invent observations; STALE/UNKNOWN never count as definitive availability.
 */
@Controller
public class ConnectorStatusFreshnessGraphQlController {

    private final ConnectorStatusFreshnessEvaluator freshnessEvaluator;
    private final TenantAuthorizationService tenantAuthorizationService;
    private final long maxFutureSkewSeconds;

    public ConnectorStatusFreshnessGraphQlController(
            ConnectorStatusFreshnessEvaluator freshnessEvaluator,
            TenantAuthorizationService tenantAuthorizationService,
            @Value("${voltgrid.station.connector-status-max-future-skew-seconds:120}") long maxFutureSkewSeconds
    ) {
        this.freshnessEvaluator = freshnessEvaluator;
        this.tenantAuthorizationService = tenantAuthorizationService;
        this.maxFutureSkewSeconds = maxFutureSkewSeconds;
    }

    @QueryMapping
    public ConnectorStatusFreshnessPolicyView connectorStatusFreshnessPolicy(
            @Argument String organizationId
    ) {
        String org = tenantAuthorizationService.resolveAuthorizedOrganizationId(organizationId);
        tenantAuthorizationService.assertAuthorized(org, Permission.STATION_READ);
        return ConnectorStatusFreshnessPolicyView.from(freshnessEvaluator, maxFutureSkewSeconds);
    }
}
