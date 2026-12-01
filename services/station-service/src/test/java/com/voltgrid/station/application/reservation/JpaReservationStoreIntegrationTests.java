package com.voltgrid.station.application.reservation;

import com.voltgrid.station.domain.reservation.ChargerConfirmedReservationMode;
import com.voltgrid.station.domain.reservation.ReservationStatus;
import com.voltgrid.station.infrastructure.persistence.jpa.JpaReservationStore;
import com.voltgrid.station.infrastructure.persistence.jpa.ReservationJpaRepository;
import com.voltgrid.station.support.PostgresTestConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest(
        properties = {
                "spring.kafka.listener.auto-startup=false",
                "voltgrid.security.require-auth=false",
                "voltgrid.ocpp.auth-required=false",
                "voltgrid.ocpp.require-secure-transport=false",
                "management.otlp.metrics.export.enabled=false"
        }
)
@Import(PostgresTestConfiguration.class)
class JpaReservationStoreIntegrationTests {

    private static final Instant NOW = Instant.parse("2026-12-01T14:30:00Z");

    @Autowired
    private JpaReservationStore store;

    @Autowired
    private ReservationJpaRepository repository;

    @BeforeEach
    void clean() {
        repository.deleteAll();
    }

    @Test
    void productionBeanIsJpaNotInMemory() {
        assertThat(store).isInstanceOf(JpaReservationStore.class);
        assertThat(store).isNotInstanceOf(InMemoryReservationStore.class);
    }

    @Test
    void requestSurvivesReloadWithChargerConfirmDisabled() {
        ReservationService service = new ReservationService(
                store,
                Clock.fixed(NOW, ZoneOffset.UTC)
        );
        assertThat(service.chargerConfirmedMode()).isEqualTo(ChargerConfirmedReservationMode.DISABLED);

        var created = service.request(
                "org_voltgrid_default",
                "driver-jpa-1",
                "ST-9",
                1,
                NOW.plusSeconds(3600),
                NOW.plusSeconds(7200),
                "idem-jpa-rsv-1",
                true
        );
        assertThat(created.status()).isEqualTo(ReservationStatus.REQUESTED);

        var reloaded = store.findById(created.id()).orElseThrow();
        assertThat(reloaded.idempotencyKey()).isEqualTo("idem-jpa-rsv-1");
        assertThat(reloaded.stationId()).isEqualTo("ST-9");

        var replay = service.request(
                "org_voltgrid_default",
                "driver-jpa-1",
                "ST-9",
                1,
                NOW.plusSeconds(3600),
                NOW.plusSeconds(7200),
                "idem-jpa-rsv-1",
                true
        );
        assertThat(replay.id()).isEqualTo(created.id());

        assertThatThrownBy(() -> service.request(
                "org_voltgrid_default",
                "driver-jpa-2",
                "ST-9",
                1,
                NOW.plusSeconds(4000),
                NOW.plusSeconds(8000),
                "idem-jpa-rsv-2",
                true
        )).isInstanceOf(ReservationConflictException.class);

        assertThatThrownBy(() -> service.confirmFromCharger(created.id()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("DISABLED");
    }
}
