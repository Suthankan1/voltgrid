package com.voltgrid.station.application.load;

import com.voltgrid.station.domain.load.V2gActivationMode;
import com.voltgrid.station.domain.load.V2gProgramStatus;
import com.voltgrid.station.infrastructure.persistence.jpa.JpaV2gStore;
import com.voltgrid.station.infrastructure.persistence.jpa.SiteEntity;
import com.voltgrid.station.infrastructure.persistence.jpa.SiteJpaRepository;
import com.voltgrid.station.infrastructure.persistence.jpa.V2gProgramEnrollmentJpaRepository;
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
class JpaV2gStoreIntegrationTests {

    private static final Instant NOW = Instant.parse("2026-12-01T20:00:00Z");
    private static final String ORG = "org_voltgrid_default";
    private static final String SITE = "site_enr04_v2g_it";

    @Autowired
    private JpaV2gStore store;

    @Autowired
    private V2gProgramEnrollmentJpaRepository repository;

    @Autowired
    private SiteJpaRepository siteRepository;

    @BeforeEach
    void clean() {
        repository.deleteAll();
        if (siteRepository.findById(SITE).isEmpty()) {
            siteRepository.saveAndFlush(new SiteEntity(SITE, ORG, "ENR-04 IT Site", "ACTIVE"));
        }
    }

    @Test
    void productionBeanIsJpaNotInMemory() {
        assertThat(store).isInstanceOf(JpaV2gStore.class);
        assertThat(store).isNotInstanceOf(InMemoryV2gStore.class);
    }

    @Test
    void enrollSurvivesReloadWithActivationDisabled() {
        V2gService service = new V2gService(store, Clock.fixed(NOW, ZoneOffset.UTC));
        assertThat(service.activationMode()).isEqualTo(V2gActivationMode.DISABLED);

        var enrollment = service.enroll(
                ORG,
                SITE,
                "station-enr04-1",
                1,
                "veh-enr04",
                "utility-dr-pilot",
                true,
                true,
                true,
                true,
                5_000,
                2_000
        );
        assertThat(enrollment.status()).isEqualTo(V2gProgramStatus.OPT_IN_RECORDED);
        assertThat(enrollment.gridExportAuthorized()).isFalse();

        var reloaded = store.findById(enrollment.id()).orElseThrow();
        assertThat(reloaded.plannedExportWatts()).isEqualTo(2_000);
        assertThat(store.listBySite(SITE)).hasSize(1);

        assertThatThrownBy(() -> service.authorizeGridExport(enrollment.id()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("DISABLED");
    }
}
