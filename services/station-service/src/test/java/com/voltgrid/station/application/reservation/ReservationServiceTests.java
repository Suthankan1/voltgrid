package com.voltgrid.station.application.reservation;

import com.voltgrid.station.domain.reservation.ChargerConfirmedReservationMode;
import com.voltgrid.station.domain.reservation.ReservationStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ReservationServiceTests {

    private static final Instant NOW = Instant.parse("2026-12-01T08:00:00Z");
    private static final Clock CLOCK = Clock.fixed(NOW, ZoneOffset.UTC);

    private ReservationService reservations;

    @BeforeEach
    void setUp() {
        reservations = new ReservationService(new InMemoryReservationStore(), CLOCK);
    }

    @Test
    void chargerConfirmStaysDisabledAndUnsupportedEvseIsRejected() {
        assertThat(reservations.chargerConfirmedMode()).isEqualTo(ChargerConfirmedReservationMode.DISABLED);

        var rejected = reservations.request(
                "org-a", "driver-1", "ST-1", 1,
                NOW.plusSeconds(3600), NOW.plusSeconds(7200),
                "idem-1", false
        );
        assertThat(rejected.status()).isEqualTo(ReservationStatus.REJECTED);
        assertThat(rejected.feeDisclosure()).isNotBlank();

        var requested = reservations.request(
                "org-a", "driver-1", "ST-1", 1,
                NOW.plusSeconds(3600), NOW.plusSeconds(7200),
                "idem-2", true
        );
        assertThat(requested.status()).isEqualTo(ReservationStatus.REQUESTED);
        assertThatThrownBy(() -> reservations.confirmFromCharger(requested.id()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("DISABLED");
    }

    @Test
    void overlapConflictIdempotentRetryAndCancelOwnership() {
        var first = reservations.request(
                "org-a", "driver-1", "ST-1", 2,
                NOW.plusSeconds(1000), NOW.plusSeconds(2000),
                "idem-a", true
        );
        var replay = reservations.request(
                "org-a", "driver-1", "ST-1", 2,
                NOW.plusSeconds(1000), NOW.plusSeconds(2000),
                "idem-a", true
        );
        assertThat(replay.id()).isEqualTo(first.id());

        assertThatThrownBy(() -> reservations.request(
                "org-a", "driver-2", "ST-1", 2,
                NOW.plusSeconds(1000), NOW.plusSeconds(2000),
                "idem-a", true
        )).isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Reservation request could not be replayed");
        assertThat(reservations.findOwned("org-b", first.id(), "driver-1")).isEmpty();
        assertThat(reservations.listOwned("org-b", "driver-1")).isEmpty();
        assertThat(reservations.listOwned("org-a", "driver-2")).isEmpty();

        assertThatThrownBy(() -> reservations.request(
                "org-a", "driver-2", "ST-1", 2,
                NOW.plusSeconds(1500), NOW.plusSeconds(2500),
                "idem-b", true
        )).isInstanceOf(ReservationConflictException.class);

        assertThatThrownBy(() -> reservations.cancel(first.id(), "driver-2", "nope"))
                .isInstanceOf(IllegalArgumentException.class);

        var canceled = reservations.cancel(first.id(), "driver-1", "changed plans");
        assertThat(canceled.status()).isEqualTo(ReservationStatus.CANCELED);
    }

    @Test
    void expiryAndNoShowPaths() {
        var pending = reservations.markPending(reservations.request(
                "org-a", "driver-1", "ST-9", 1,
                NOW.plusSeconds(500), NOW.plusSeconds(1500),
                "idem-exp", true
        ).id());
        assertThat(pending.status()).isEqualTo(ReservationStatus.PENDING);

        // Fixed clock: expiresAt = NOW+15m, so expireIfNeeded should not expire yet.
        assertThat(reservations.expireIfNeeded(pending.id()).status()).isEqualTo(ReservationStatus.PENDING);

        Clock later = Clock.fixed(NOW.plusSeconds(20 * 60), ZoneOffset.UTC);
        ReservationService laterService = new ReservationService(
                // reuse store via pending id — need shared store
                new InMemoryReservationStore(), later
        );
        // Re-seed on later service for expiry assertion with shared store:
        InMemoryReservationStore shared = new InMemoryReservationStore();
        ReservationService early = new ReservationService(shared, CLOCK);
        ReservationService late = new ReservationService(shared, later);
        var r = early.request(
                "org-a", "driver-1", "ST-8", 1,
                NOW.plusSeconds(500), NOW.plusSeconds(1500),
                "idem-late", true
        );
        assertThat(late.expireIfNeeded(r.id()).status()).isEqualTo(ReservationStatus.EXPIRED);

        var forNoShow = early.request(
                "org-a", "driver-1", "ST-7", 1,
                NOW.plusSeconds(3000), NOW.plusSeconds(4000),
                "idem-ns", true
        );
        early.markPending(forNoShow.id());
        assertThat(early.markNoShow(forNoShow.id()).status()).isEqualTo(ReservationStatus.NO_SHOW);
    }
}
