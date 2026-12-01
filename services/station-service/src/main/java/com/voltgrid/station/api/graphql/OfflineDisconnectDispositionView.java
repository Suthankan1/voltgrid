package com.voltgrid.station.api.graphql;

import com.voltgrid.station.domain.resilience.OfflineDisconnectDisposition;

public record OfflineDisconnectDispositionView(
        boolean markPendingCommandUncertain,
        boolean queueReconciliationCandidate,
        boolean allowRemoteCommandDispatch,
        boolean allowUniversalOfflineStart,
        String billingPosture,
        String detail
) {
    public static OfflineDisconnectDispositionView from(OfflineDisconnectDisposition disposition) {
        return new OfflineDisconnectDispositionView(
                disposition.markPendingCommandUncertain(),
                disposition.queueReconciliationCandidate(),
                disposition.allowRemoteCommandDispatch(),
                disposition.allowUniversalOfflineStart(),
                disposition.billingPosture().name(),
                disposition.detail()
        );
    }
}
