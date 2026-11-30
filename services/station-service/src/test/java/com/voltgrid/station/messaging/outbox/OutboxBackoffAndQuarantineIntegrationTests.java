package com.voltgrid.station.messaging.outbox;

import com.voltgrid.station.support.PostgresTestConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(
        properties = {
                "voltgrid.kafka.outbox.relay-enabled=false",
                "voltgrid.station.command-dispatch.recovery-enabled=false",
                "voltgrid.station.command-timeout.enabled=false",
                "voltgrid.security.require-auth=false"
        }
)
@Import(PostgresTestConfiguration.class)
class OutboxBackoffAndQuarantineIntegrationTests {

    @Autowired
    private OutboxEventRepository repository;

    @Autowired
    private OutboxRelayService relayService;

    @BeforeEach
    void clean() {
        repository.deleteAll();
        repository.flush();
    }

    @Test
    void shouldQuarantinePoisonEventWhenMaxRetriesExceededAndAllowReplay() {
        UUID poisonEventId = UUID.randomUUID();
        OutboxEventEntity poisonEvent = new OutboxEventEntity(
                poisonEventId,
                "ChargingStation",
                "STATION-POISON-001",
                "StationStatusChanged",
                "{\"stationId\":\"STATION-POISON-001\"}",
                Instant.now(),
                Instant.now()
        );

        // Record 5 failures
        for (int i = 0; i < 5; i++) {
            poisonEvent.recordFailure("Simulated broker rejection #" + (i + 1), Instant.now());
        }
        repository.saveAndFlush(poisonEvent);

        assertThat(repository.count()).isEqualTo(1);
        assertThat(repository.findById(poisonEventId).orElseThrow().getRetryCount()).isEqualTo(5);

        // Quarantined count check
        long quarantined = repository.countByPublishedAtIsNullAndRetryCountGreaterThanEqual(5);
        assertThat(quarantined).isEqualTo(1);

        // Poison events must not be claimable; ignore unrelated rows if a shared context inserts one.
        var nextToPublish = repository.findNextUnpublishedForUpdate();
        assertThat(nextToPublish.map(OutboxEventEntity::getId)).isNotEqualTo(Optional.of(poisonEventId));
        if (nextToPublish.isEmpty()) {
            // Preferred steady state when this test owns the outbox table exclusively.
        } else {
            assertThat(nextToPublish.get().getRetryCount()).isLessThan(5);
        }

        // Safe operator replay operation
        int requeued = relayService.requeueQuarantinedEvents();
        assertThat(requeued).isEqualTo(1);

        // After replay, quarantined count becomes 0 and event is eligible again
        assertThat(repository.countByPublishedAtIsNullAndRetryCountGreaterThanEqual(5)).isEqualTo(0);
        var eligibleAgain = repository.findNextUnpublishedForUpdate();
        assertThat(eligibleAgain).isPresent();
        assertThat(eligibleAgain.get().getId()).isEqualTo(poisonEventId);
        assertThat(eligibleAgain.get().getRetryCount()).isEqualTo(0);
        assertThat(eligibleAgain.get().getLastError()).isNull();
    }

    @Test
    void shouldEnforceBackoffBeforeRetryingFailedEvent() {
        UUID eventId = UUID.randomUUID();
        OutboxEventEntity event = new OutboxEventEntity(
                eventId,
                "ChargingStation",
                "STATION-BACKOFF-001",
                "StationStatusChanged",
                "{\"stationId\":\"STATION-BACKOFF-001\"}",
                Instant.now(),
                Instant.now()
        );

        // Simulate 1 failure that just occurred right now
        event.recordFailure("Temporary broker timeout", Instant.now());
        repository.save(event);

        // Attempting immediate poll while within backoff window (500ms for retry 1)
        var pollImmediately = repository.findNextUnpublishedForUpdate();
        assertThat(pollImmediately).isEmpty();
    }
}
