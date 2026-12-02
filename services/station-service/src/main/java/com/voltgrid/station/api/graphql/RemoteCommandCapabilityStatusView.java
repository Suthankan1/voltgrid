package com.voltgrid.station.api.graphql;

public record RemoteCommandCapabilityStatusView(
        boolean startStopCapabilityGated,
        boolean unlockEnabled,
        boolean resetEnabled,
        boolean changeAvailabilityEnabled,
        boolean firmwareUpdateEnabled,
        boolean commercialActivationWired
) {
    public static RemoteCommandCapabilityStatusView current() {
        return new RemoteCommandCapabilityStatusView(
                true,
                false,
                false,
                false,
                false,
                false
        );
    }
}
