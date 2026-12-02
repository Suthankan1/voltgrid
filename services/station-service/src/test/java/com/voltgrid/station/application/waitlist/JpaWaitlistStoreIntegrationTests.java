package com.voltgrid.station.application.waitlist;

import com.voltgrid.station.domain.waitlist.GuaranteedStartTimeMode;
import com.voltgrid.station.domain.waitlist.WaitlistStatus;
import com.voltgrid.station.infrastructure.persistence.jpa.JpaWaitlistStore;
import com.voltgrid.station.infrastructure.persistence.jpa.WaitlistEntryJpaRepository;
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
class JpaWaitlistStoreIntegrationTests {

    private static final Instant NOW = Instant.parse("2026-12-01T14:45:00Z");

    @Autowired
    private JpaWaitlistStore store;

    @Autowired
    private WaitlistEntryJpaRepository repository;

    @BeforeEach
    void clean() {
        repository.deleteAll();
    }

    @Test
    void productionBeanIsJpaNotInMemory() {
        assertThat(store).isInstanceOf(JpaWaitlistStore.class);
        assertThat(store).isNotInstanceOf(InMemoryWaitlistStore.class);
    }

    @Test
    void joinSurvivesReloadWithGuaranteedStartDisabled() {
        WaitlistService service = new WaitlistService(
                store,
                Clock.fixed(NOW, ZoneOffset.UTC)
        );
        assertThat(service.guaranteedStartMode()).isEqualTo(GuaranteedStartTimeMode.DISABLED);

        var joined = service.join(
                "org_voltgrid_default",
                "driver-wl-1",
                "ST-7",
                2,
                2,
                600
        );
        assertThat(joined.status()).isEqualTo(WaitlistStatus.WAITING);
        assertThat(joined.etaUncertain()).isTrue();
        assertThat(joined.position()).isEqualTo(1);

        var reloaded = store.findById(joined.id()).orElseThrow();
        assertThat(reloaded.stationId()).isEqualTo("ST-7");
        assertThat(store.listActive("org_voltgrid_default", "ST-7", 2)).hasSize(1);

        assertThatThrownBy(() -> service.join(
                "org_voltgrid_default",
                "driver-wl-1",
                "ST-7",
                2,
                10,
                600
        )).isInstanceOf(DuplicateWaitlistException.class);

        service.cancel(joined.id(), "driver-wl-1");
        assertThat(store.findActive("org_voltgrid_default", "ST-7", 2, "driver-wl-1")).isEmpty();
    }
}
