package com.voltgrid.station.api.graphql;

import com.voltgrid.station.application.reservation.ReservationService;
import com.voltgrid.station.domain.reservation.ChargerConfirmedReservationMode;
import com.voltgrid.station.domain.reservation.Reservation;
import com.voltgrid.station.domain.reservation.ReservationStatus;

public record ReservationView(
        String id,
        String organizationId,
        String driverSubjectId,
        String stationId,
        int evseId,
        ReservationStatus status,
        String windowStart,
        String windowEnd,
        String expiresAt,
        String feeDisclosure,
        String cancellationReason,
        boolean capabilityOk,
        boolean chargerConfirmed,
        String createdAt,
        String updatedAt
) {
    public static ReservationView from(Reservation reservation) {
        boolean confirmed = reservation.status() == ReservationStatus.CONFIRMED
                && ReservationService.CHARGER_CONFIRMED_MODE != ChargerConfirmedReservationMode.DISABLED;
        return new ReservationView(
                reservation.id(),
                reservation.organizationId(),
                reservation.driverSubjectId(),
                reservation.stationId(),
                reservation.evseId(),
                reservation.status(),
                reservation.windowStart().toString(),
                reservation.windowEnd().toString(),
                reservation.expiresAt().toString(),
                reservation.feeDisclosure(),
                reservation.cancellationReason(),
                reservation.capabilityOk(),
                confirmed,
                reservation.createdAt().toString(),
                reservation.updatedAt().toString()
        );
    }
}
