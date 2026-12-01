package com.voltgrid.station.application.load;

import com.voltgrid.station.domain.load.SmartChargingDispatchMode;
import com.voltgrid.station.infrastructure.persistence.jpa.JpaSmartChargingStore;
import com.voltgrid.station.infrastructure.persistence.jpa.SiteEntity;
import com.voltgrid.station.infrastructure.persistence.jpa.SiteJpaRepository;
import com.voltgrid.station.infrastructure.persistence.jpa.SmartChargingScheduleJpaRepository;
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
class JpaSmartChargingStoreIntegrationTests {

    private static final Instant NOW = Instant.parse("2026-12-01T19:00:00Z");
    private static final String ORG = "org_voltgrid_default";
    private static final String SITE = "site_enr02_smart_it";

    @Autowired
    private JpaSmartChargingStore store;

    @Autowired
    private SmartChargingScheduleJpaRepository repository;

    @Autowired
    private SiteJpaRepository siteRepository;

    @BeforeEach
    void clean() {
        repository.deleteAll();
        if (siteRepository.findById(SITE).isEmpty()) {
            siteRepository.saveAndFlush(new SiteEntity(SITE, ORG, "ENR-02 IT Site", "ACTIVE"));
        }
    }

    @Test
    void productionBeanIsJpaNotInMemory() {
        assertThat(store).isInstanceOf(JpaSmartChargingStore.class);
        assertThat(store).isNotInstanceOf(InMemorySmartChargingStore.class);
    }

    @Test
    void planAndOverrideSurviveReloadWithDispatchDisabled() {
        SmartChargingService service = new SmartChargingService(store, Clock.fixed(NOW, ZoneOffset.UTC));
        assertThat(service.dispatchMode()).isEqualTo(SmartChargingDispatchMode.DISABLED);

        var planned = service.plan(
                ORG,
                SITE,
                "station-enr02-1",
                1,
                "veh-enr02",
                NOW.plusSeconds(8 * 3600),
                20_000L,
                32,
                16,
                true
        );
        assertThat(planned.readinessGuaranteed()).isFalse();

        var overridden = service.overrideWithinLimit(planned.id(), 24);
        assertThat(overridden.plannedAmps()).isEqualTo(24);

        var listed = store.listBySite(SITE);
        assertThat(listed).hasSize(2);
        assertThat(store.findById(planned.id()).orElseThrow().status().name()).isEqualTo("SUPERSEDED");
        assertThat(store.findById(overridden.id()).orElseThrow().plannedAmps()).isEqualTo(24);

        assertThatThrownBy(() -> service.dispatchLiveProfile(overridden.id()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("DISABLED");
        assertThat(service.mayClaimReadinessGuarantee(overridden)).isFalse();
    }
}
