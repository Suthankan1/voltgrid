package com.voltgrid.station.application.reservation;

import com.voltgrid.station.domain.reservation.Reservation;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Unit-test / local-fixture store only. Production uses {@code JpaReservationStore}.
 */
public class InMemoryReservationStore implements ReservationStore {

    private final Map<String, Reservation> byId = new ConcurrentHashMap<>();

    @Override
    public Reservation save(Reservation reservation) {
        byId.put(reservation.id(), reservation);
        return reservation;
    }

    @Override
    public Optional<Reservation> findById(String reservationId) {
        return Optional.ofNullable(byId.get(reservationId));
    }

    @Override
    public Optional<Reservation> findByIdempotencyKey(String organizationId, String idempotencyKey) {
        return byId.values().stream()
                .filter(r -> r.organizationId().equals(organizationId)
                        && r.idempotencyKey().equals(idempotencyKey))
                .findFirst();
    }

    @Override
    public List<Reservation> listByEvse(String organizationId, String stationId, int evseId) {
        List<Reservation> result = new ArrayList<>();
        for (Reservation reservation : byId.values()) {
            if (reservation.organizationId().equals(organizationId)
                    && reservation.stationId().equals(stationId)
                    && reservation.evseId() == evseId) {
                result.add(reservation);
            }
        }
        result.sort(Comparator.comparing(Reservation::windowStart));
        return result;
    }

    @Override
    public List<Reservation> listByDriver(String organizationId, String driverSubjectId) {
        List<Reservation> result = new ArrayList<>();
        for (Reservation reservation : byId.values()) {
            if (reservation.organizationId().equals(organizationId)
                    && reservation.driverSubjectId().equals(driverSubjectId)) {
                result.add(reservation);
            }
        }
        result.sort(Comparator.comparing(Reservation::windowStart).reversed());
        return result;
    }
}
