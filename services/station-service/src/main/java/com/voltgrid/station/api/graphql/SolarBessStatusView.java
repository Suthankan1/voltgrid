package com.voltgrid.station.api.graphql;

import com.voltgrid.station.application.load.SolarBessService;
import com.voltgrid.station.domain.load.SolarBessDispatchMode;

public record SolarBessStatusView(
        String dispatchMode,
        boolean liveInverterDispatchAllowed,
        boolean shadowPlanningAllowed,
        boolean safeFallbackPreferredOnStaleTelemetry
) {
    public static SolarBessStatusView current() {
        SolarBessDispatchMode mode = SolarBessService.DISPATCH_MODE;
        return new SolarBessStatusView(
                mode.name(),
                mode != SolarBessDispatchMode.DISABLED,
                true,
                true
        );
    }
}
