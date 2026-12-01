package com.voltgrid.station.application.resilience;

import com.voltgrid.station.domain.CommandStatus;
import com.voltgrid.station.domain.resilience.OfflineDisconnectDisposition;
import org.springframework.stereotype.Component;

/**
 * Applies OPS-05 disconnect disposition to optional PAY-06 reconciliation intake.
 * No-op when transaction id is missing — never invents a session or settled charge.
 */
@Component
public class OfflineResilienceReconciliationHook {

    private final OfflineResiliencePolicyService policy;
    private final OfflineResilienceReconciliationPort reconciliationPort;

    public OfflineResilienceReconciliationHook(
            OfflineResiliencePolicyService policy,
            OfflineResilienceReconciliationPort reconciliationPort
    ) {
        this.policy = policy;
        this.reconciliationPort = reconciliationPort;
    }

    public OfflineDisconnectDisposition onStationDisconnect(
            String organizationId,
            String stationId,
            String transactionId,
            CommandStatus relatedCommandStatus
    ) {
        OfflineDisconnectDisposition disposition = policy.dispositionForDisconnect(
                relatedCommandStatus, transactionId
        );
        if (disposition.queueReconciliationCandidate()
                && organizationId != null && !organizationId.isBlank()
                && stationId != null && !stationId.isBlank()) {
            reconciliationPort.openIncompleteSessionCandidate(
                    organizationId,
                    stationId,
                    transactionId,
                    disposition.detail()
            );
        }
        return disposition;
    }
}
