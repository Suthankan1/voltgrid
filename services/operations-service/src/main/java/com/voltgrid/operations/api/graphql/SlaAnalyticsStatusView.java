package com.voltgrid.operations.api.graphql;

import com.voltgrid.operations.application.sla.SlaAnalyticsService;

public record SlaAnalyticsStatusView(
        String publicUptimeClaimMode,
        boolean publicUptimeClaimAllowed,
        boolean zeroDenominatorCountsAsPerfect
) {
    public static SlaAnalyticsStatusView current() {
        return new SlaAnalyticsStatusView(
                SlaAnalyticsService.PUBLIC_UPTIME_CLAIM_MODE.name(),
                false,
                false
        );
    }
}
