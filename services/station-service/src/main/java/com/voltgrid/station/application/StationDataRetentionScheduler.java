package com.voltgrid.station.application;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Duration;

/**
 * Optional operational retention for published outbox rows.
 *
 * <p>Defaults keep this bean unregistered. When enabled, purge stays off unless
 * {@code voltgrid.data-retention.purge-enabled=true} — dry-run only otherwise.
 * Never touches administrative audit, memberships, credentials, or personal data.
 */
@Component
@ConditionalOnProperty(
        name = "voltgrid.data-retention.enabled",
        havingValue = "true"
)
public class StationDataRetentionScheduler {

    private static final Logger log = LoggerFactory.getLogger(StationDataRetentionScheduler.class);

    private final StationDataRetentionService retentionService;
    private final Duration outboxRetention;
    private final boolean purgeEnabled;

    public StationDataRetentionScheduler(
            StationDataRetentionService retentionService,
            @Value("${voltgrid.data-retention.outbox-retention:30d}") Duration outboxRetention,
            @Value("${voltgrid.data-retention.purge-enabled:false}") boolean purgeEnabled
    ) {
        if (outboxRetention == null || outboxRetention.isNegative() || outboxRetention.isZero()) {
            throw new IllegalArgumentException("outboxRetention must be positive");
        }
        this.retentionService = retentionService;
        this.outboxRetention = outboxRetention;
        this.purgeEnabled = purgeEnabled;
    }

    @Scheduled(fixedDelayString = "${voltgrid.data-retention.poll-delay-ms:3600000}")
    public void runRetentionPass() {
        if (purgeEnabled) {
            int purged = retentionService.purgePublishedOutboxEvents(outboxRetention);
            log.info(
                    "Retention purge pass removed {} published outbox events older than {}",
                    purged,
                    outboxRetention
            );
            return;
        }

        long candidates = retentionService.dryRunPublishedOutboxEvents(outboxRetention);
        log.info(
                "Retention dry-run pass counted {} published outbox candidates older than {} (purge disabled)",
                candidates,
                outboxRetention
        );
    }
}
