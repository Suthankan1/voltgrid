package com.voltgrid.station.application.resilience;

import com.voltgrid.station.domain.CommandStatus;
import com.voltgrid.station.domain.resilience.OfflineDisconnectDisposition;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

@ExtendWith(MockitoExtension.class)
class OfflineResilienceReconciliationHookTests {

    @Mock
    private OfflineResilienceReconciliationPort reconciliationPort;

    private OfflineResilienceReconciliationHook hook;

    @BeforeEach
    void setUp() {
        hook = new OfflineResilienceReconciliationHook(
                new OfflineResiliencePolicyService(),
                reconciliationPort
        );
    }

    @Test
    void opensIncompleteSessionCandidateWhenTransactionKnown() {
        OfflineDisconnectDisposition disposition = hook.onStationDisconnect(
                "org-1", "STATION-1", "txn-1", CommandStatus.PENDING
        );

        assertThat(disposition.queueReconciliationCandidate()).isTrue();
        assertThat(disposition.allowRemoteCommandDispatch()).isFalse();
        verify(reconciliationPort).openIncompleteSessionCandidate(
                eq("org-1"), eq("STATION-1"), eq("txn-1"), eq(disposition.detail())
        );
    }

    @Test
    void doesNotOpenCandidateWithoutTransactionId() {
        OfflineDisconnectDisposition disposition = hook.onStationDisconnect(
                "org-1", "STATION-1", null, CommandStatus.PENDING
        );

        assertThat(disposition.queueReconciliationCandidate()).isFalse();
        verify(reconciliationPort, never()).openIncompleteSessionCandidate(
                eq("org-1"), eq("STATION-1"), eq(null), eq(disposition.detail())
        );
        verifyNoInteractions(reconciliationPort);
    }
}
