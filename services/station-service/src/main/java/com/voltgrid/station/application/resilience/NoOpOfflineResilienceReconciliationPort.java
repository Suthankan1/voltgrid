package com.voltgrid.station.application.resilience;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Default OPS-05 port: records intent only. Does not open PAY-06 queue rows until explicitly wired
 * under authorized reconcile permissions (keeps foundation free of invented settlement).
 */
@Component
public class NoOpOfflineResilienceReconciliationPort implements OfflineResilienceReconciliationPort {

    private static final Logger log = LoggerFactory.getLogger(NoOpOfflineResilienceReconciliationPort.class);

    @Override
    public void openIncompleteSessionCandidate(
            String organizationId,
            String stationId,
            String transactionId,
            String details
    ) {
        log.debug(
                "OPS-05 reconciliation candidate deferred (no-op port): org={} station={} tx={} detail={}",
                organizationId, stationId, transactionId, details
        );
    }
}
