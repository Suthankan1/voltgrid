package com.voltgrid.station.application.resilience;

import com.voltgrid.station.domain.CommandStatus;
import com.voltgrid.station.domain.command.LiveHardwareDispatchMode;
import com.voltgrid.station.domain.resilience.ChargerOfflineCapabilityMode;
import com.voltgrid.station.domain.resilience.DisconnectBillingPosture;
import com.voltgrid.station.domain.resilience.OfflineDisconnectDisposition;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class OfflineResiliencePolicyServiceTests {

    private final OfflineResiliencePolicyService policy = new OfflineResiliencePolicyService();

    @Test
    void chargerOfflineAndLiveDispatchStayDisabled() {
        assertThat(policy.chargerOfflineCapabilityMode()).isEqualTo(ChargerOfflineCapabilityMode.DISABLED);
        assertThat(OfflineResiliencePolicyService.LIVE_HARDWARE_DISPATCH_MODE)
                .isEqualTo(LiveHardwareDispatchMode.DISABLED);
        assertThat(policy.mayOfferUniversalOfflineStart()).isFalse();
        assertThat(policy.mayAuthorizeLocallyOffline()).isFalse();
        assertThat(policy.mayDispatchRemoteCommandWhileStationOffline()).isFalse();
    }

    @Test
    void pendingCommandBecomesUncertainWithoutDefinitiveBillingWhenNoSession() {
        OfflineDisconnectDisposition disposition = policy.dispositionForDisconnect(
                CommandStatus.PENDING, null
        );

        assertThat(disposition.markPendingCommandUncertain()).isTrue();
        assertThat(disposition.queueReconciliationCandidate()).isFalse();
        assertThat(disposition.allowRemoteCommandDispatch()).isFalse();
        assertThat(disposition.allowUniversalOfflineStart()).isFalse();
        assertThat(disposition.billingPosture()).isEqualTo(DisconnectBillingPosture.NO_DEFINITIVE_BILLING);
    }

    @Test
    void disconnectWithSessionQueuesReconciliationCandidateNotSettlement() {
        OfflineDisconnectDisposition disposition = policy.dispositionForDisconnect(
                CommandStatus.REQUESTED, "txn-1"
        );

        assertThat(disposition.markPendingCommandUncertain()).isFalse();
        assertThat(disposition.queueReconciliationCandidate()).isTrue();
        assertThat(disposition.billingPosture())
                .isEqualTo(DisconnectBillingPosture.QUEUE_RECONCILIATION_CANDIDATE);
        assertThat(policy.shouldOpenIncompleteSessionReconciliation("txn-1")).isTrue();
        assertThat(policy.shouldOpenIncompleteSessionReconciliation(" ")).isFalse();
    }
}
