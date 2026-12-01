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
                "voltgrid.data-retention.purge-enabled=true",
                "voltgrid.data-retention.outbox-retention=30d",
                "voltgrid.data-retention.poll-delay-ms=3600000"
        }
)
@Import(PostgresTestConfiguration.class)
class StationDataRetentionSchedulerPurgeIntegrationTests {

    @Autowired
    private StationDataRetentionScheduler retentionScheduler;

    @Autowired
    private OutboxEventRepository repository;

    @BeforeEach
    void clean() {
        repository.deleteAll();
    }

    @Test
    void purgePassRemovesOnlyPublishedEventsOlderThanWindow() {
        Instant now = Instant.now();
        Instant oldCutoff = now.minus(Duration.ofDays(30));

        OutboxEventEntity oldPublished = new OutboxEventEntity(
                UUID.randomUUID(),
                "Station",
                "STATION-RETENTION-PURGE",
                "StationStatusChanged",
                "{}",
                oldCutoff.minus(Duration.ofDays(15)),
                oldCutoff.minus(Duration.ofDays(15))
        );
        oldPublished.markPublished(oldCutoff.minus(Duration.ofDays(15)));
        repository.save(oldPublished);

        OutboxEventEntity recentPublished = new OutboxEventEntity(
                UUID.randomUUID(),
                "Station",
                "STATION-RETENTION-PURGE",
                "StationStatusChanged",
                "{}",
                now.minus(Duration.ofDays(5)),
                now.minus(Duration.ofDays(5))
        );
        recentPublished.markPublished(now.minus(Duration.ofDays(5)));
        repository.save(recentPublished);

        OutboxEventEntity unpublished = new OutboxEventEntity(
                UUID.randomUUID(),
                "Station",
                "STATION-RETENTION-PURGE",
                "StationStatusChanged",
                "{}",
                oldCutoff.minus(Duration.ofDays(15)),
                oldCutoff.minus(Duration.ofDays(15))
        );
        repository.save(unpublished);

        retentionScheduler.runRetentionPass();

        assertThat(repository.findById(oldPublished.getId())).isEmpty();
        assertThat(repository.findById(recentPublished.getId())).isPresent();
        assertThat(repository.findById(unpublished.getId())).isPresent();
        assertThat(repository.count()).isEqualTo(2);
    }
}
