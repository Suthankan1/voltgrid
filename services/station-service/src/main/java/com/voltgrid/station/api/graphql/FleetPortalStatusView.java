package com.voltgrid.station.api.graphql;

import com.voltgrid.station.application.fleet.FleetPortalService;

public record FleetPortalStatusView(
        String financeViewMode,
        boolean financeViewsEnabled,
        boolean readinessClaimAllowed
) {
    public static FleetPortalStatusView current() {
        return new FleetPortalStatusView(
                FleetPortalService.FINANCE_VIEW_MODE.name(),
                false,
                false
        );
    }
}
