package com.voltgrid.station.application.reservation;

import com.voltgrid.station.domain.reservation.Reservation;

import java.util.List;
import java.util.Optional;

public interface ReservationStore {

    Reservation save(Reservation reservation);

    Optional<Reservation> findById(String reservationId);

    Optional<Reservation> findByIdempotencyKey(String organizationId, String idempotencyKey);

    List<Reservation> listByEvse(String organizationId, String stationId, int evseId);

    List<Reservation> listByDriver(String organizationId, String driverSubjectId);
}
