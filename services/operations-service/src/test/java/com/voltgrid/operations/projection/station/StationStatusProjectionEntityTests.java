package com.voltgrid.operations.projection.station;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class StationStatusProjectionEntityTests {

    @Test
    void shouldRejectEqualTimestampWithoutCausalSequence() {
        var timestamp = Instant.parse("2026-09-13T17:00:00Z");
        var initialEventId = UUID.randomUUID();
        var nextEventId = UUID.randomUUID();

        var entity = new StationStatusProjectionEntity(
                "STATION-001",
                "ONLINE",
                initialEventId,
                timestamp,
                timestamp
        );

        boolean applied = entity.apply(
                nextEventId,
                "OFFLINE",
                timestamp, // Exact same millisecond, no sequence
                timestamp.plusMillis(10)
        );

        assertThat(applied).isFalse();
        assertThat(entity.getCurrentStatus()).isEqualTo("ONLINE");
        assertThat(entity.getLastEventId()).isEqualTo(initialEventId);
    }

    @Test
    void shouldAcceptEqualTimestampWhenCausalSequenceAdvances() {
        var timestamp = Instant.parse("2026-09-13T17:00:00Z");
        var initialEventId = UUID.randomUUID();
        var nextEventId = UUID.randomUUID();

        var entity = new StationStatusProjectionEntity(
                "STATION-001",
                null,
                "ONLINE",
                initialEventId,
                timestamp,
                timestamp,
                1L
        );

        boolean applied = entity.apply(
                nextEventId,
                "OFFLINE",
                timestamp,
                timestamp.plusMillis(10),
                2L
        );

        assertThat(applied).isTrue();
        assertThat(entity.getCurrentStatus()).isEqualTo("OFFLINE");
        assertThat(entity.getLastEventId()).isEqualTo(nextEventId);
        assertThat(entity.getSequenceNumber()).isEqualTo(2L);
    }

    @Test
    void shouldRejectStaleOlderTimestamp() {
        var timestamp = Instant.parse("2026-09-13T17:00:00Z");
        var initialEventId = UUID.randomUUID();

        var entity = new StationStatusProjectionEntity(
                "STATION-001",
                "ONLINE",
                initialEventId,
                timestamp,
                timestamp
        );

        boolean applied = entity.apply(
                UUID.randomUUID(),
                "OFFLINE",
                timestamp.minusSeconds(10), // Older timestamp
                timestamp
        );

        assertThat(applied).isFalse();
        assertThat(entity.getCurrentStatus()).isEqualTo("ONLINE");
    }

    @Test
    void shouldRejectDuplicateEventId() {
        var timestamp = Instant.parse("2026-09-13T17:00:00Z");
        var eventId = UUID.randomUUID();

        var entity = new StationStatusProjectionEntity(
                "STATION-001",
                "ONLINE",
                eventId,
                timestamp,
                timestamp
        );

        boolean applied = entity.apply(
                eventId, // Duplicate event
                "OFFLINE",
                timestamp.plusSeconds(10),
                timestamp.plusSeconds(10)
        );

        assertThat(applied).isFalse();
        assertThat(entity.getCurrentStatus()).isEqualTo("ONLINE");
    }

    @Test
    void shouldRejectEqualTimestampArrivalOrderFlipsWithoutSequence() {
        // BUG-010 fail-closed: equal timestamps without causal sequence must not
        // last-write-win based on Kafka arrival order.
        var equalTimestamp = Instant.parse("2026-09-13T17:00:00Z");
        var eventIdA = UUID.randomUUID();
        var eventIdB = UUID.randomUUID();

        var entityScenario1 = new StationStatusProjectionEntity(
                "STATION-001",
                "ONLINE",
                eventIdA,
                equalTimestamp,
                equalTimestamp
        );
        assertThat(entityScenario1.apply(eventIdB, "OFFLINE", equalTimestamp, equalTimestamp.plusMillis(1)))
                .isFalse();
        assertThat(entityScenario1.getCurrentStatus()).isEqualTo("ONLINE");

        var entityScenario2 = new StationStatusProjectionEntity(
                "STATION-001",
                "OFFLINE",
                eventIdB,
                equalTimestamp,
                equalTimestamp
        );
        assertThat(entityScenario2.apply(eventIdA, "ONLINE", equalTimestamp, equalTimestamp.plusMillis(1)))
                .isFalse();
        assertThat(entityScenario2.getCurrentStatus()).isEqualTo("OFFLINE");
    }
}
