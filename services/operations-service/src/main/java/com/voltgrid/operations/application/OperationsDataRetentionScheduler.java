package com.voltgrid.operations.application;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Duration;

/**
 * Optional operational retention for processed event receipts.
 *
 * <p>Defaults keep this bean unregistered. When enabled, purge stays off unless
 * {@code voltgrid.data-retention.purge-enabled=true} — dry-run only otherwise.
 * Never touches personal data tables; ADM-02 counsel gates still block broader purge.
 */
@Component
@ConditionalOnProperty(
        name = "voltgrid.data-retention.enabled",
        havingValue = "true"
)
public class OperationsDataRetentionScheduler {

    private static final Logger log = LoggerFactory.getLogger(OperationsDataRetentionScheduler.class);

    private final OperationsDataRetentionService retentionService;
    private final Duration receiptRetention;
    private final boolean purgeEnabled;

    public OperationsDataRetentionScheduler(
            OperationsDataRetentionService retentionService,
            @Value("${voltgrid.data-retention.receipt-retention:90d}") Duration receiptRetention,
            @Value("${voltgrid.data-retention.purge-enabled:false}") boolean purgeEnabled
    ) {
        if (receiptRetention == null || receiptRetention.isNegative() || receiptRetention.isZero()) {
            throw new IllegalArgumentException("receiptRetention must be positive");
        }
        this.retentionService = retentionService;
        this.receiptRetention = receiptRetention;
        this.purgeEnabled = purgeEnabled;
    }

    @Scheduled(fixedDelayString = "${voltgrid.data-retention.poll-delay-ms:3600000}")
    public void runRetentionPass() {
        if (purgeEnabled) {
            int purged = retentionService.purgeProcessedReceipts(receiptRetention);
            log.info(
                    "Retention purge pass removed {} processed receipts older than {}",
                    purged,
                    receiptRetention
            );
            return;
        }

        long candidates = retentionService.dryRunProcessedReceipts(receiptRetention);
        log.info(
                "Retention dry-run pass counted {} processed receipt candidates older than {} (purge disabled)",
                candidates,
                receiptRetention
        );
    }
}
