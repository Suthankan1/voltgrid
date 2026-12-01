package com.voltgrid.station.api.graphql;

import com.voltgrid.station.application.waitlist.WaitlistService;
import com.voltgrid.station.domain.waitlist.GuaranteedStartTimeMode;

public record WaitlistStatusGateView(
        String guaranteedStartTimeMode,
        boolean guaranteedStartEnabled,
        int minEtaSamples,
        boolean etaAlwaysUncertain
) {
    public static WaitlistStatusGateView current() {
        GuaranteedStartTimeMode mode = WaitlistService.GUARANTEED_START_MODE;
        return new WaitlistStatusGateView(
                mode.name(),
                mode != GuaranteedStartTimeMode.DISABLED,
                WaitlistService.MIN_ETA_SAMPLES,
                true
        );
    }
}
