package com.voltgrid.station.api.graphql;

import com.voltgrid.station.application.micromobility.MicromobilityService;
import com.voltgrid.station.domain.micromobility.BatterySwapMode;

public record MicromobilityStatusView(
        String batterySwapMode,
        boolean batterySwapAllowed,
        boolean profileRegistrationAllowed
) {
    public static MicromobilityStatusView current() {
        BatterySwapMode mode = MicromobilityService.BATTERY_SWAP_MODE;
        return new MicromobilityStatusView(
                mode.name(),
                mode != BatterySwapMode.DISABLED,
                true
        );
    }
}
