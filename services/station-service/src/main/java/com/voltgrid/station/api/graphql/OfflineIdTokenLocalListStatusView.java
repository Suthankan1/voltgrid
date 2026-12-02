package com.voltgrid.station.api.graphql;

import com.voltgrid.station.application.auth.OfflineIdTokenLocalListPolicyService;
import com.voltgrid.station.domain.auth.OfflineLocalListMode;

/**
 * AUTH-02 GraphQL projection. {@code OfflineLocalListMode} stays DISABLED.
 */
public record OfflineIdTokenLocalListStatusView(
        String offlineLocalListMode,
        boolean sendLocalListEnabled,
        boolean localListSyncAllowed,
        boolean offlineIdTokenAuthorizationAllowed,
        boolean commercialActivationWired
) {
    public static OfflineIdTokenLocalListStatusView from(OfflineIdTokenLocalListPolicyService policy) {
        OfflineLocalListMode mode = policy.offlineLocalListMode();
        return new OfflineIdTokenLocalListStatusView(
                mode.name(),
                policy.sendLocalListEnabled(),
                policy.maySyncLocalListToCharger(),
                policy.mayAuthorizeIdTokenFromLocalListOffline(),
                false
        );
    }
}
