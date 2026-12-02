package com.voltgrid.station.api.graphql;

import com.voltgrid.station.application.routing.RoutePlannerService;
import com.voltgrid.station.domain.routing.LicensedRoutingProviderMode;

public record RoutePlannerStatusView(
        String licensedRoutingProviderMode,
        boolean liveProviderAllowed,
        boolean syntheticPlansAllowed,
        boolean arrivalSocGuaranteed,
        boolean chargerAvailabilityGuaranteed
) {
    public static RoutePlannerStatusView current() {
        LicensedRoutingProviderMode mode = RoutePlannerService.PROVIDER_MODE;
        return new RoutePlannerStatusView(
                mode.name(),
                mode != LicensedRoutingProviderMode.DISABLED,
                true,
                false,
                false
        );
    }
}
