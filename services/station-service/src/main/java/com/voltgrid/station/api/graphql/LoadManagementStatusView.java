package com.voltgrid.station.api.graphql;

import com.voltgrid.station.application.load.LoadManagementService;
import com.voltgrid.station.domain.load.DynamicLoadControlMode;

public record LoadManagementStatusView(
        String dynamicControlMode,
        boolean dynamicRemoteDispatchAllowed,
        boolean staticAllocationAllowed
) {
    public static LoadManagementStatusView current() {
        DynamicLoadControlMode mode = LoadManagementService.DYNAMIC_MODE;
        return new LoadManagementStatusView(
                mode.name(),
                mode != DynamicLoadControlMode.DISABLED,
                true
        );
    }
}
