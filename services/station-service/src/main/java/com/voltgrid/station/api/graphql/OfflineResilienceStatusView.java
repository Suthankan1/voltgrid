package com.voltgrid.station.api.graphql;

import com.voltgrid.station.application.resilience.OfflineResiliencePolicyService;

public record OfflineResilienceStatusView(
        String chargerOfflineCapabilityMode,
        String liveHardwareDispatchMode,
        boolean universalOfflineStartAllowed,
        boolean remoteCommandWhileOfflineAllowed,
        boolean localOfflineAuthorizationAllowed
) {
    public static OfflineResilienceStatusView from(OfflineResiliencePolicyService policy) {
        return new OfflineResilienceStatusView(
                OfflineResiliencePolicyService.CHARGER_OFFLINE_CAPABILITY_MODE.name(),
                OfflineResiliencePolicyService.LIVE_HARDWARE_DISPATCH_MODE.name(),
                policy.mayOfferUniversalOfflineStart(),
                policy.mayDispatchRemoteCommandWhileStationOffline(),
                policy.mayAuthorizeLocallyOffline()
        );
    }
}
