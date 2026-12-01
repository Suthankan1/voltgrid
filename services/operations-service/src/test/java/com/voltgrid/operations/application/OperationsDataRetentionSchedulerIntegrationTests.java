package com.voltgrid.operations.application;

import com.voltgrid.operations.PostgresTestConfiguration;
import com.voltgrid.operations.messaging.idempotency.ProcessedEventReceiptEntity;
import com.voltgrid.operations.messaging.idempotency.ProcessedEventReceiptRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(
        properties = {
                "spring.kafka.listener.auto-startup=false",
                "voltgrid.security.require-auth=false",
                "voltgrid.data-retention.enabled=true",
                "voltgrid.data-retention.purge-enabled=false",
                "voltgrid.data-retention.receipt-retention=90d",
                "voltgrid.data-retention.poll-delay-ms=3600000"
        }
)
@Import(PostgresTestConfiguration.class)
class OperationsDataRetentionSchedulerIntegrationTests {

    @Autowired
    private OperationsDataRetentionScheduler retentionScheduler;

    @Autowired
    private ProcessedEventReceiptRepository repository;

    @BeforeEach
    void clean() {
        repository.deleteAll();
    }

    @Test
    void dryRunPassLeavesReceiptCandidatesIntact() {
        Instant cutoff = Instant.now().minus(Duration.ofDays(90));
        ProcessedEventReceiptEntity oldReceipt = new ProcessedEventReceiptEntity(
                UUID.randomUUID(),
                "StationStatusChanged",
                cutoff.minus(Duration.ofDays(5))
        );
        repository.save(oldReceipt);

        retentionScheduler.runRetentionPass();

        assertThat(repository.findById(oldReceipt.getEventId())).isPresent();
        assertThat(repository.count()).isEqualTo(1);
    }
}
