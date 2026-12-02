package com.voltgrid.station.api.graphql;

import com.voltgrid.station.domain.micromobility.MicromobilityCompatibility;

public record MicromobilityCompatibilityView(
        MicromobilityCompatibility result,
        boolean batterySwapClaimed
) {
    public static MicromobilityCompatibilityView from(MicromobilityCompatibility result) {
        return new MicromobilityCompatibilityView(result, false);
    }
}
