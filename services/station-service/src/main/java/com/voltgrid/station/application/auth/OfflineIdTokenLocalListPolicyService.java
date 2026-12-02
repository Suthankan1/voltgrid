package com.voltgrid.station.application.auth;

import com.voltgrid.station.domain.auth.OfflineLocalListMode;
import org.springframework.stereotype.Service;

/**
 * AUTH-02 offline idToken lifecycle residual.
 * Holds {@link OfflineLocalListMode#DISABLED} so OCPP {@code SendLocalList} / charger-side
 * local authorization list sync cannot be claimed as live. Distinct from AUTH-01 online
 * fingerprint issue/revoke and from OPS-05 charger offline capability.
 */
@Service
public class OfflineIdTokenLocalListPolicyService {

    public static final OfflineLocalListMode OFFLINE_LOCAL_LIST_MODE = OfflineLocalListMode.DISABLED;

    public OfflineLocalListMode offlineLocalListMode() {
        return OFFLINE_LOCAL_LIST_MODE;
    }

    /**
     * SendLocalList / local-list push to chargers stays off while mode is DISABLED.
     */
    public boolean maySyncLocalListToCharger() {
        return OFFLINE_LOCAL_LIST_MODE != OfflineLocalListMode.DISABLED;
    }

    /**
     * Offline idToken accept on charger hardware stays off while mode is DISABLED.
     */
    public boolean mayAuthorizeIdTokenFromLocalListOffline() {
        return OFFLINE_LOCAL_LIST_MODE != OfflineLocalListMode.DISABLED;
    }

    public boolean sendLocalListEnabled() {
        return maySyncLocalListToCharger();
    }
}
