package com.voltgrid.station.application;

import com.voltgrid.station.messaging.outbox.OutboxEventEntity;
import com.voltgrid.station.messaging.outbox.OutboxEventRepository;
import com.voltgrid.station.support.PostgresTestConfiguration;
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
                "voltgrid.kafka.outbox.relay-enabled=false",
                "voltgrid.security.require-auth=false",
                "voltgrid.data-retention.enabled=true",
                "voltgrid.data-retention.purge-enabled=false",
                "voltgrid.data-retention.outbox-retention=30d",
                "voltgrid.data-retention.poll-delay-ms=3600000"
        }
)
@Import(PostgresTestConfiguration.class)
class StationDataRetentionSchedulerIntegrationTests {

    @Autowired
    private StationDataRetentionScheduler retentionScheduler;

    @Autowired
    private OutboxEventRepository repository;

    @BeforeEach
    void clean() {
        repository.deleteAll();
    }

    @Test
    void dryRunPassLeavesPublishedCandidatesIntact() {
        Instant now = Instant.now();
        Instant oldCutoff = now.minus(Duration.ofDays(30));

        OutboxEventEntity oldPublished = new OutboxEventEntity(
                UUID.randomUUID(),
                "Station",
                "STATION-RETENTION-1",
                "StationStatusChanged",
                "{}",
                oldCutoff.minus(Duration.ofDays(15)),
                oldCutoff.minus(Duration.ofDays(15))
        );
        oldPublished.markPublished(oldCutoff.minus(Duration.ofDays(15)));
        repository.save(oldPublished);

        retentionScheduler.runRetentionPass();

        assertThat(repository.findById(oldPublished.getId())).isPresent();
        assertThat(repository.count()).isEqualTo(1);
    }
}
