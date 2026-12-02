package com.voltgrid.station.persistence;

import com.voltgrid.station.infrastructure.persistence.jpa.ReservationEntity;
import com.voltgrid.station.infrastructure.persistence.jpa.ReservationJpaRepository;
import com.voltgrid.station.support.PostgresTestConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Concurrent cancel/expire-style saves on the same reservation row must fail closed
 * via JPA {@code @Version} rather than last-write-wins.
 */
@SpringBootTest(
        properties = {
                "voltgrid.kafka.outbox.relay-enabled=false",
                "spring.kafka.listener.auto-startup=false"
        }
)
@Import(PostgresTestConfiguration.class)
class ReservationOptimisticLockIntegrationTests {

    private static final String RESERVATION_ID = "res-lock-001";
    private static final Instant T0 = Instant.parse("2026-12-02T08:00:00Z");

    @Autowired
    private ReservationJpaRepository reservationRepository;

    @Autowired
    private TransactionTemplate transactionTemplate;

    @BeforeEach
    void seed() {
        reservationRepository.findById(RESERVATION_ID).ifPresent(reservationRepository::delete);
        reservationRepository.flush();
        reservationRepository.saveAndFlush(new ReservationEntity(
                RESERVATION_ID,
                "org_voltgrid_default",
                "driver-lock-001",
                "STATION-RES-LOCK-001",
                1,
                "PENDING",
                T0,
                T0.plusSeconds(3600),
                T0.plusSeconds(900),
                "idem-lock-001",
                "fee disclosure",
                null,
                true,
                T0,
                T0
        ));
    }

    @Test
    void concurrentStaleReservationWriteIsRejected() {
        ReservationEntity first = reservationRepository.findById(RESERVATION_ID).orElseThrow();
        ReservationEntity second = reservationRepository.findById(RESERVATION_ID).orElseThrow();
        assertThat(first.getRowVersion()).isEqualTo(second.getRowVersion());

        transactionTemplate.executeWithoutResult(status -> {
            ReservationEntity loaded = reservationRepository.findById(RESERVATION_ID).orElseThrow();
            loaded.replaceMutableState("CANCELED", T0.plusSeconds(60), "driver cancel", T0.plusSeconds(1));
            reservationRepository.saveAndFlush(loaded);
        });

        second.replaceMutableState("EXPIRED", T0.plusSeconds(30), "timeout", T0.plusSeconds(2));

        assertThatThrownBy(() -> transactionTemplate.executeWithoutResult(status ->
                reservationRepository.saveAndFlush(second)
        )).isInstanceOf(ObjectOptimisticLockingFailureException.class);

        ReservationEntity reloaded = reservationRepository.findById(RESERVATION_ID).orElseThrow();
        assertThat(reloaded.getStatus()).isEqualTo("CANCELED");
        assertThat(reloaded.getCancellationReason()).isEqualTo("driver cancel");
        assertThat(reloaded.getRowVersion()).isGreaterThan(0L);
    }
}
