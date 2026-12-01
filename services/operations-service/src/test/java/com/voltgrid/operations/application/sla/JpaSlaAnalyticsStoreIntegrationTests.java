package com.voltgrid.operations.application.sla;

import com.voltgrid.operations.PostgresTestConfiguration;
import com.voltgrid.operations.domain.sla.PublicUptimeClaimMode;
import com.voltgrid.operations.domain.sla.SlaMetricType;
import com.voltgrid.operations.domain.sla.SlaScopeType;
import com.voltgrid.operations.infrastructure.persistence.sla.JpaSlaAnalyticsStore;
import com.voltgrid.operations.infrastructure.persistence.sla.SlaMetricSnapshotJpaRepository;
import com.voltgrid.operations.infrastructure.persistence.sla.SlaObservationWindowJpaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(
        properties = {
                "spring.kafka.listener.auto-startup=false",
                "voltgrid.security.require-auth=false"
        }
)
@Import(PostgresTestConfiguration.class)
class JpaSlaAnalyticsStoreIntegrationTests {

    private static final Instant NOW = Instant.parse("2026-12-01T13:40:00Z");

    @Autowired
    private JpaSlaAnalyticsStore store;

    @Autowired
    private SlaObservationWindowJpaRepository windowRepository;

    @Autowired
    private SlaMetricSnapshotJpaRepository metricRepository;

    @BeforeEach
    void clean() {
        metricRepository.deleteAll();
        windowRepository.deleteAll();
    }

    @Test
    void productionBeanIsJpaNotInMemory() {
        assertThat(store).isInstanceOf(JpaSlaAnalyticsStore.class);
        assertThat(store).isNotInstanceOf(InMemorySlaAnalyticsStore.class);
    }

    @Test
    void metricsSurviveReloadAndPublicUptimeClaimsStayDisabled() {
        SlaAnalyticsService service = new SlaAnalyticsService(
                store,
                Clock.fixed(NOW, ZoneOffset.UTC)
        );
        assertThat(service.publicUptimeClaimMode()).isEqualTo(PublicUptimeClaimMode.DISABLED);

        var window = service.openWindow(
                "org-sla",
                SlaScopeType.SITE,
                "site-9",
                NOW.minusSeconds(3600),
                NOW,
                "Asia/Colombo"
        );
        var zero = service.computeRatioMetric(
                window.id(), SlaMetricType.AVAILABILITY, 0, 0, "no samples"
        );
        assertThat(zero.insufficientData()).isTrue();
        assertThat(zero.ratioBps()).isNull();
        assertThat(service.mayPublishPublicUptimeClaim(zero)).isFalse();

        var ok = service.computeRatioMetric(
                window.id(), SlaMetricType.SUCCESSFUL_START_RATIO, 9, 10, "receipts"
        );
        assertThat(ok.ratioBps()).isEqualTo(9000);

        var reloadedWindow = store.findWindow(window.id()).orElseThrow();
        assertThat(reloadedWindow.scopeId()).isEqualTo("site-9");
        assertThat(store.findMetric(window.id(), SlaMetricType.SUCCESSFUL_START_RATIO))
                .get()
                .extracting(m -> m.ratioBps())
                .isEqualTo(9000);
        assertThat(store.listMetrics("org-sla")).hasSize(2);
    }
}
