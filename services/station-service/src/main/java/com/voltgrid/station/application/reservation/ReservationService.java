package com.voltgrid.station.application.reservation;

import com.voltgrid.station.domain.reservation.ChargerConfirmedReservationMode;
import com.voltgrid.station.domain.reservation.Reservation;
import com.voltgrid.station.domain.reservation.ReservationStatus;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * DRV-08 reservation request foundation.
 * Local REQUESTED/PENDING is never a charger-confirmed guarantee.
 * {@link ChargerConfirmedReservationMode#DISABLED} blocks promotion to CONFIRMED.
 */
@Service
public class ReservationService {

    public static final ChargerConfirmedReservationMode CHARGER_CONFIRMED_MODE =
            ChargerConfirmedReservationMode.DISABLED;
    public static final String DEFAULT_FEE_DISCLOSURE =
            "Hold/no-show fees disclosed at booking; payment capture DISABLED in this foundation.";
    public static final Duration DEFAULT_EXPIRY = Duration.ofMinutes(15);

    private final ReservationStore store;
    private final Clock clock;
    private final ConcurrentHashMap<String, Object> evseLocks = new ConcurrentHashMap<>();

    public ReservationService(ReservationStore store, Clock clock) {
        this.store = store;
        this.clock = clock;
    }

    public ChargerConfirmedReservationMode chargerConfirmedMode() {
        return CHARGER_CONFIRMED_MODE;
    }

    public Optional<Reservation> findOwned(String organizationId, String reservationId, String driverSubjectId) {
        requireNonBlank(organizationId, "organizationId");
        requireNonBlank(reservationId, "reservationId");
        requireNonBlank(driverSubjectId, "driverSubjectId");
        return store.findById(reservationId.trim())
                .filter(r -> r.organizationId().equals(organizationId.trim())
                        && r.driverSubjectId().equals(driverSubjectId.trim()));
    }

    public List<Reservation> listOwned(String organizationId, String driverSubjectId) {
        requireNonBlank(organizationId, "organizationId");
        requireNonBlank(driverSubjectId, "driverSubjectId");
        return store.listByDriver(organizationId.trim(), driverSubjectId.trim());
    }

    private static Reservation replayForDriver(Reservation reservation, String driverSubjectId) {
        if (!reservation.driverSubjectId().equals(driverSubjectId)) {
            throw new IllegalArgumentException("Reservation request could not be replayed");
        }
        return reservation;
    }

    public Reservation request(
            String organizationId,
            String driverSubjectId,
            String stationId,
            int evseId,
            Instant windowStart,
            Instant windowEnd,
            String idempotencyKey,
            boolean capabilityOk
    ) {
        requireNonBlank(organizationId, "organizationId");
        requireNonBlank(driverSubjectId, "driverSubjectId");
        requireNonBlank(stationId, "stationId");
        requireNonBlank(idempotencyKey, "idempotencyKey");
        Objects.requireNonNull(windowStart, "windowStart");
        Objects.requireNonNull(windowEnd, "windowEnd");
        if (evseId <= 0) {
            throw new IllegalArgumentException("evseId must be > 0");
        }
        if (!windowEnd.isAfter(windowStart)) {
            throw new IllegalArgumentException("windowEnd must be after windowStart");
        }

        Optional<Reservation> existing = store.findByIdempotencyKey(organizationId, idempotencyKey.trim());
        if (existing.isPresent()) {
            return replayForDriver(existing.get(), driverSubjectId.trim());
        }

        if (!capabilityOk) {
            Instant now = clock.instant();
            Reservation rejected = new Reservation(
                    "rsv_" + UUID.randomUUID().toString().replace("-", ""),
                    organizationId.trim(),
                    driverSubjectId.trim(),
                    stationId.trim(),
                    evseId,
                    ReservationStatus.REJECTED,
                    windowStart,
                    windowEnd,
                    now.plus(DEFAULT_EXPIRY),
                    idempotencyKey.trim(),
                    DEFAULT_FEE_DISCLOSURE,
                    "EVSE unsupported or capability unknown",
                    false,
                    now,
                    now
            );
            return store.save(rejected);
        }

        String lockKey = organizationId + "|" + stationId + "|" + evseId;
        Object lock = evseLocks.computeIfAbsent(lockKey, k -> new Object());
        synchronized (lock) {
            existing = store.findByIdempotencyKey(organizationId, idempotencyKey.trim());
            if (existing.isPresent()) {
                return replayForDriver(existing.get(), driverSubjectId.trim());
            }
            for (Reservation other : store.listByEvse(organizationId, stationId, evseId)) {
                if (other.isActiveHold() && other.overlaps(windowStart, windowEnd)) {
                    throw new ReservationConflictException(
                            "Overlapping reservation on EVSE " + stationId + "/" + evseId
                    );
                }
            }
            Instant now = clock.instant();
            Reservation created = new Reservation(
                    "rsv_" + UUID.randomUUID().toString().replace("-", ""),
                    organizationId.trim(),
                    driverSubjectId.trim(),
                    stationId.trim(),
                    evseId,
                    ReservationStatus.REQUESTED,
                    windowStart,
                    windowEnd,
                    now.plus(DEFAULT_EXPIRY),
                    idempotencyKey.trim(),
                    DEFAULT_FEE_DISCLOSURE,
                    null,
                    true,
                    now,
                    now
            );
            return store.save(created);
        }
    }

    public Reservation markPending(String reservationId) {
        Reservation current = require(reservationId);
        if (current.status() != ReservationStatus.REQUESTED) {
            throw new IllegalStateException("Only REQUESTED can move to PENDING");
        }
        return saveStatus(current, ReservationStatus.PENDING, null);
    }

    /**
     * Charger/OCPI confirmation path — gated DISABLED in this foundation.
     */
    public Reservation confirmFromCharger(String reservationId) {
        if (CHARGER_CONFIRMED_MODE == ChargerConfirmedReservationMode.DISABLED) {
            throw new IllegalStateException(
                    "Charger-confirmed reservations are DISABLED; local booking is not a guarantee"
            );
        }
        Reservation current = require(reservationId);
        return saveStatus(current, ReservationStatus.CONFIRMED, null);
    }

    public Reservation cancel(String reservationId, String driverSubjectId, String reason) {
        Reservation current = require(reservationId);
        if (!current.driverSubjectId().equals(driverSubjectId)) {
            throw new IllegalArgumentException("Reservation not owned by driver");
        }
        if (!current.isActiveHold() && current.status() != ReservationStatus.UNCERTAIN) {
            return current;
        }
        return saveStatus(current, ReservationStatus.CANCELED, reason);
    }

    public Reservation expireIfNeeded(String reservationId) {
        Reservation current = require(reservationId);
        Instant now = clock.instant();
        if (current.isActiveHold() && !now.isBefore(current.expiresAt())) {
            return saveStatus(current, ReservationStatus.EXPIRED, "hold expired");
        }
        return current;
    }

    public Reservation markNoShow(String reservationId) {
        Reservation current = require(reservationId);
        if (current.status() != ReservationStatus.CONFIRMED && current.status() != ReservationStatus.PENDING) {
            throw new IllegalStateException("No-show only from PENDING/CONFIRMED");
        }
        return saveStatus(current, ReservationStatus.NO_SHOW, "driver no-show");
    }

    private Reservation saveStatus(Reservation current, ReservationStatus status, String reason) {
        Instant now = clock.instant();
        Reservation updated = new Reservation(
                current.id(), current.organizationId(), current.driverSubjectId(), current.stationId(),
                current.evseId(), status, current.windowStart(), current.windowEnd(), current.expiresAt(),
                current.idempotencyKey(), current.feeDisclosure(), reason, current.capabilityOk(),
                current.createdAt(), now
        );
        return store.save(updated);
    }

    private Reservation require(String reservationId) {
        requireNonBlank(reservationId, "reservationId");
        return store.findById(reservationId)
                .orElseThrow(() -> new IllegalArgumentException("Reservation not found"));
    }

    private static void requireNonBlank(String value, String name) {
        Objects.requireNonNull(value, name);
        if (value.isBlank()) {
            throw new IllegalArgumentException(name + " must not be blank");
        }
    }
}
