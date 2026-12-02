package com.voltgrid.station.messaging.event;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public record StationStatusChangedEvent(
        UUID eventId,
        String stationId,
        String previousStatus,
        String currentStatus,
        Instant occurredAt,
        String organizationId,
        long sequenceNumber
) {

    /**
     * Convenience overload without organization. Sequence must be positive — legacy
     * zero-default overloads are removed so equal-timestamp / unsequenced paths cannot
     * silently emit {@code sequenceNumber=0}.
     */
    public StationStatusChangedEvent(
            UUID eventId,
            String stationId,
            String previousStatus,
            String currentStatus,
            Instant occurredAt,
            long sequenceNumber
    ) {
        this(eventId, stationId, previousStatus, currentStatus, occurredAt, null, sequenceNumber);
    }

    public StationStatusChangedEvent {
        Objects.requireNonNull(
                eventId,
                "eventId must not be null"
        );

        Objects.requireNonNull(
                occurredAt,
                "occurredAt must not be null"
        );

        if (stationId == null || stationId.isBlank()) {
            throw new IllegalArgumentException(
                    "stationId must not be blank"
            );
        }

        if (previousStatus == null
                || previousStatus.isBlank()) {

            throw new IllegalArgumentException(
                    "previousStatus must not be blank"
            );
        }

        if (currentStatus == null
                || currentStatus.isBlank()) {

            throw new IllegalArgumentException(
                    "currentStatus must not be blank"
            );
        }

        if (previousStatus.equals(currentStatus)) {
            throw new IllegalArgumentException(
                    "previousStatus and currentStatus must differ"
            );
        }

        if (sequenceNumber <= 0L) {
            throw new IllegalArgumentException(
                    "sequenceNumber must be positive"
            );
        }
    }
}
