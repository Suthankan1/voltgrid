package com.voltgrid.station.api.graphql;

import com.voltgrid.station.application.load.V2gService;
import com.voltgrid.station.domain.load.V2gActivationMode;

public record V2gStatusView(
        String activationMode,
        boolean gridExportAllowed,
        boolean bidirectionalDispatchAllowed,
        boolean optInRecordingAllowed
) {
    public static V2gStatusView current() {
        V2gActivationMode mode = V2gService.ACTIVATION_MODE;
        return new V2gStatusView(
                mode.name(),
                mode != V2gActivationMode.DISABLED,
                false,
                true
        );
    }
}
