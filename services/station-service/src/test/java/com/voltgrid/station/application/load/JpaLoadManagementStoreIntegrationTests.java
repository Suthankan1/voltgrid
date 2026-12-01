package com.voltgrid.station.application.load;

import com.voltgrid.station.domain.load.DynamicLoadControlMode;
import com.voltgrid.station.infrastructure.persistence.jpa.JpaLoadManagementStore;
import com.voltgrid.station.infrastructure.persistence.jpa.SiteEntity;
import com.voltgrid.station.infrastructure.persistence.jpa.SiteImportLimitJpaRepository;
import com.voltgrid.station.infrastructure.persistence.jpa.SiteJpaRepository;
import com.voltgrid.station.infrastructure.persistence.jpa.StaticLoadAllocationJpaRepository;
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
class JpaLoadManagementStoreIntegrationTests {

    private static final Instant NOW = Instant.parse("2026-12-01T18:20:00Z");
    private static final String ORG = "org_voltgrid_default";
    private static final String SITE = "site_enr01_load_it";

    @Autowired
    private JpaLoadManagementStore store;

    @Autowired
    private SiteImportLimitJpaRepository limitRepository;

    @Autowired
    private StaticLoadAllocationJpaRepository allocationRepository;

    @Autowired
    private SiteJpaRepository siteRepository;

    @BeforeEach
    void clean() {
        allocationRepository.deleteAll();
        limitRepository.deleteAll();
        siteRepository.deleteAll();
        siteRepository.saveAndFlush(new SiteEntity(SITE, ORG, "ENR-01 IT Site", "ACTIVE"));
    }

    @Test
    void productionBeanIsJpaNotInMemory() {
        assertThat(store).isInstanceOf(JpaLoadManagementStore.class);
        assertThat(store).isNotInstanceOf(InMemoryLoadManagementStore.class);
    }

    @Test
    void publishAndAllocateSurviveReloadWithDynamicDisabled() {
        LoadManagementService service = new LoadManagementService(store, Clock.fixed(NOW, ZoneOffset.UTC));
        assertThat(service.dynamicMode()).isEqualTo(DynamicLoadControlMode.DISABLED);

        var limit = service.publishImportLimit(
                ORG,
                SITE,
                100,
                3,
                "electrical-partner-survey",
                "host-ops",
                NOW.minusSeconds(60)
        );
        var allocation = service.allocateStatic(ORG, SITE, "station-enr-1", 1, 32);
        assertThat(allocation.importLimitId()).isEqualTo(limit.id());

        var reloaded = store.findActiveLimit(SITE).orElseThrow();
        assertThat(reloaded.limitAmps()).isEqualTo(100);
        assertThat(service.remainingAmps(SITE)).isEqualTo(68);

        assertThatThrownBy(() -> service.dispatchDynamicProfile("station-enr-1", 1, 16))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("DISABLED");
    }
}
