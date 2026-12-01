package com.voltgrid.station.api.graphql;

import com.voltgrid.station.application.load.SmartChargingService;
import com.voltgrid.station.domain.load.SmartChargingDispatchMode;

public record SmartChargingStatusView(
        String dispatchMode,
        boolean liveProfileDispatchAllowed,
        boolean schedulePlanningAllowed,
        boolean readinessGuaranteeAllowed
) {
    public static SmartChargingStatusView current() {
        SmartChargingDispatchMode mode = SmartChargingService.DISPATCH_MODE;
        return new SmartChargingStatusView(
                mode.name(),
                mode != SmartChargingDispatchMode.DISABLED,
                true,
                false
        );
    }
}
