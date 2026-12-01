package com.voltgrid.station.api.graphql;

import com.voltgrid.station.application.host.HostPortalQueryService;

/**
 * HOST-01 gate status. Finance and uptime claims stay DISABLED in this pilot.
 */
public record HostPortalStatusView(
        String pilotMode,
        String financeViewMode,
        boolean uptimeClaimAllowed,
        boolean financeViewsEnabled
) {
    public static HostPortalStatusView current() {
        return new HostPortalStatusView(
                HostPortalQueryService.PILOT_MODE.name(),
                HostPortalQueryService.FINANCE_VIEW_MODE.name(),
                false,
                false
        );
    }
}
