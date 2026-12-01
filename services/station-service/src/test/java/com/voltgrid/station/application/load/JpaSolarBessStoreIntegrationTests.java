package com.voltgrid.station.application.load;

import com.voltgrid.station.domain.load.SolarBessDispatchMode;
import com.voltgrid.station.domain.load.SolarBessPlanStatus;
import com.voltgrid.station.infrastructure.persistence.jpa.JpaSolarBessStore;
import com.voltgrid.station.infrastructure.persistence.jpa.SiteEntity;
import com.voltgrid.station.infrastructure.persistence.jpa.SiteJpaRepository;
import com.voltgrid.station.infrastructure.persistence.jpa.SiteSolarBessSnapshotJpaRepository;
import com.voltgrid.station.infrastructure.persistence.jpa.SolarBessOptimizationPlanJpaRepository;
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
class JpaSolarBessStoreIntegrationTests {

    private static final Instant NOW = Instant.parse("2026-12-01T19:30:00Z");
    private static final String ORG = "org_voltgrid_default";
    private static final String SITE = "site_enr03_solar_it";

    @Autowired
    private JpaSolarBessStore store;

    @Autowired
    private SiteSolarBessSnapshotJpaRepository snapshotRepository;

    @Autowired
    private SolarBessOptimizationPlanJpaRepository planRepository;

    @Autowired
    private SiteJpaRepository siteRepository;

    @BeforeEach
    void clean() {
        planRepository.deleteAll();
        snapshotRepository.deleteAll();
        if (siteRepository.findById(SITE).isEmpty()) {
            siteRepository.saveAndFlush(new SiteEntity(SITE, ORG, "ENR-03 IT Site", "ACTIVE"));
        }
    }

    @Test
    void productionBeanIsJpaNotInMemory() {
        assertThat(store).isInstanceOf(JpaSolarBessStore.class);
        assertThat(store).isNotInstanceOf(InMemorySolarBessStore.class);
    }

    @Test
    void ingestAndPlanSurviveReloadWithDispatchDisabled() {
        SolarBessService service = new SolarBessService(store, Clock.fixed(NOW, ZoneOffset.UTC));
        assertThat(service.dispatchMode()).isEqualTo(SolarBessDispatchMode.DISABLED);

        var snapshot = service.ingestTelemetry(
                ORG,
                SITE,
                NOW.minusSeconds(30),
                5_000L,
                8_000L,
                -2_000L,
                55,
                10,
                90,
                10_000,
                10_000,
                15_000,
                false
        );
        assertThat(snapshot.safeFallbackActive()).isFalse();

        var plan = service.plan(snapshot.id(), -3_000, 12_000);
        assertThat(plan.status()).isEqualTo(SolarBessPlanStatus.OPTIMIZED_SHADOW);
        assertThat(plan.liveDispatchAuthorized()).isFalse();

        var reloaded = store.findLatestSnapshot(SITE).orElseThrow();
        assertThat(reloaded.id()).isEqualTo(snapshot.id());
        assertThat(store.listActivePlans(SITE)).extracting(p -> p.id()).containsExactly(plan.id());

        assertThatThrownBy(() -> service.dispatchLiveSetpoint(plan.id()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("DISABLED");
        assertThat(service.mayAuthorizePartnerIntegration()).isFalse();
    }
}
