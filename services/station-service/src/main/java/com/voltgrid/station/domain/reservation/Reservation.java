package com.voltgrid.station.domain.reservation;

import java.time.Instant;
import java.util.Objects;

public record Reservation(
        String id,
        String organizationId,
        String driverSubjectId,
        String stationId,
        int evseId,
        ReservationStatus status,
        Instant windowStart,
        Instant windowEnd,
        Instant expiresAt,
        String idempotencyKey,
        String feeDisclosure,
        String cancellationReason,
        boolean capabilityOk,
        Instant createdAt,
        Instant updatedAt
) {
    public Reservation {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(organizationId, "organizationId");
        Objects.requireNonNull(driverSubjectId, "driverSubjectId");
        Objects.requireNonNull(stationId, "stationId");
        Objects.requireNonNull(status, "status");
        Objects.requireNonNull(windowStart, "windowStart");
        Objects.requireNonNull(windowEnd, "windowEnd");
        Objects.requireNonNull(expiresAt, "expiresAt");
        Objects.requireNonNull(idempotencyKey, "idempotencyKey");
        Objects.requireNonNull(feeDisclosure, "feeDisclosure");
        Objects.requireNonNull(createdAt, "createdAt");
        Objects.requireNonNull(updatedAt, "updatedAt");
        if (evseId <= 0) {
            throw new IllegalArgumentException("evseId must be > 0");
        }
        if (!windowEnd.isAfter(windowStart)) {
            throw new IllegalArgumentException("windowEnd must be after windowStart");
        }
    }

    public boolean isActiveHold() {
        return status == ReservationStatus.REQUESTED
                || status == ReservationStatus.PENDING
                || status == ReservationStatus.CONFIRMED;
    }

    public boolean overlaps(Instant otherStart, Instant otherEnd) {
        return windowStart.isBefore(otherEnd) && otherStart.isBefore(windowEnd);
    }
}
