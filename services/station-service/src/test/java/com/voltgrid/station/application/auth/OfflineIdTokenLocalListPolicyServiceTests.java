package com.voltgrid.station.application.auth;

import com.voltgrid.station.domain.auth.OfflineLocalListMode;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class OfflineIdTokenLocalListPolicyServiceTests {

    private final OfflineIdTokenLocalListPolicyService policy = new OfflineIdTokenLocalListPolicyService();

    @Test
    void offlineLocalListModeStaysDisabled() {
        assertThat(policy.offlineLocalListMode()).isEqualTo(OfflineLocalListMode.DISABLED);
        assertThat(OfflineIdTokenLocalListPolicyService.OFFLINE_LOCAL_LIST_MODE)
                .isEqualTo(OfflineLocalListMode.DISABLED);
    }

    @Test
    void sendLocalListAndOfflineAuthorizeStayOffWhileDisabled() {
        assertThat(policy.sendLocalListEnabled()).isFalse();
        assertThat(policy.maySyncLocalListToCharger()).isFalse();
        assertThat(policy.mayAuthorizeIdTokenFromLocalListOffline()).isFalse();
    }
}
