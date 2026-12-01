package com.voltgrid.station.application.routing;

import com.voltgrid.station.domain.routing.LicensedRoutingProviderMode;
import com.voltgrid.station.domain.routing.RoutePlanStatus;
import com.voltgrid.station.domain.routing.RouteStopFreshness;
import com.voltgrid.station.infrastructure.persistence.jpa.JpaRoutePlannerStore;
import com.voltgrid.station.infrastructure.persistence.jpa.RoutePlanRequestJpaRepository;
import com.voltgrid.station.infrastructure.persistence.jpa.RoutePlanStopJpaRepository;
import com.voltgrid.station.support.PostgresTestConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;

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
class JpaRoutePlannerStoreIntegrationTests {

    private static final Instant NOW = Instant.parse("2026-12-01T17:00:00Z");
    private static final String ORG = "org_voltgrid_default";

    @Autowired
    private JpaRoutePlannerStore store;

    @Autowired
    private RoutePlanRequestJpaRepository requestRepository;

    @Autowired
    private RoutePlanStopJpaRepository stopRepository;

    @BeforeEach
    void clean() {
        stopRepository.deleteAll();
        requestRepository.deleteAll();
    }

    @Test
    void productionBeanIsJpaNotInMemory() {
        assertThat(store).isInstanceOf(JpaRoutePlannerStore.class);
        assertThat(store).isNotInstanceOf(InMemoryRoutePlannerStore.class);
    }

    @Test
    void planSurvivesReloadWithProviderDisabled() {
        RoutePlannerService service = new RoutePlannerService(
                store,
                Clock.fixed(NOW, ZoneOffset.UTC)
        );
        assertThat(service.providerMode()).isEqualTo(LicensedRoutingProviderMode.DISABLED);

        var planned = service.plan(
                ORG,
                "driver-route-1",
                new BigDecimal("6.927100"),
                new BigDecimal("79.861200"),
                new BigDecimal("7.290600"),
                new BigDecimal("80.633700"),
                null,
                "CCS2",
                true,
                true,
                true,
                RouteStopFreshness.UNKNOWN
        );
        assertThat(planned.status()).isEqualTo(RoutePlanStatus.PLANNED_SYNTHETIC);
        assertThat(planned.stops()).isNotEmpty();

        var reloaded = store.findById(planned.id()).orElseThrow();
        assertThat(reloaded.status()).isEqualTo(RoutePlanStatus.PLANNED_SYNTHETIC);
        assertThat(reloaded.stops()).hasSize(planned.stops().size());
        assertThat(reloaded.uncertaintyNote()).containsIgnoringCase("not guaranteed");
        assertThat(service.mayClaimGuaranteedArrivalSoc(reloaded)).isFalse();
    }
}
