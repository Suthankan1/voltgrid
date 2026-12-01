package com.voltgrid.operations.application.maintenance;

import com.voltgrid.operations.PostgresTestConfiguration;
import com.voltgrid.operations.domain.maintenance.AnomalyReviewStatus;
import com.voltgrid.operations.domain.maintenance.AutomatedShutdownMode;
import com.voltgrid.operations.infrastructure.persistence.maintenance.JpaAnomalyAlertStore;
import com.voltgrid.operations.infrastructure.persistence.maintenance.MaintenanceAnomalyAlertJpaRepository;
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
class JpaAnomalyAlertStoreIntegrationTests {

    private static final Instant NOW = Instant.parse("2026-12-01T13:45:00Z");

    @Autowired
    private JpaAnomalyAlertStore store;

    @Autowired
    private MaintenanceAnomalyAlertJpaRepository repository;

    @BeforeEach
    void clean() {
        repository.deleteAll();
    }

    @Test
    void productionBeanIsJpaNotInMemory() {
        assertThat(store).isInstanceOf(JpaAnomalyAlertStore.class);
        assertThat(store).isNotInstanceOf(InMemoryAnomalyAlertStore.class);
    }

    @Test
    void shadowAlertsSurviveReloadWithAutomatedShutdownDisabled() {
        PredictiveMaintenanceService service = new PredictiveMaintenanceService(
                store,
                Clock.fixed(NOW, ZoneOffset.UTC)
        );
        assertThat(service.automatedShutdownMode()).isEqualTo(AutomatedShutdownMode.DISABLED);

        var created = service.evaluateStaleTelemetry("org-anom", "ST-1", 1, 5).orElseThrow();
        assertThat(created.reviewStatus()).isEqualTo(AnomalyReviewStatus.PENDING);
        assertThat(created.ruleCode()).isEqualTo(PredictiveMaintenanceService.RULE_STALE_TELEMETRY);

        var reloaded = store.findById(created.id()).orElseThrow();
        assertThat(reloaded.stationId()).isEqualTo("ST-1");
        assertThat(reloaded.sampleSize()).isEqualTo(5);

        var reviewed = service.review(created.id(), AnomalyReviewStatus.CONFIRMED);
        assertThat(reviewed.reviewStatus()).isEqualTo(AnomalyReviewStatus.CONFIRMED);
        assertThat(store.findById(created.id()).orElseThrow().reviewedAt()).isEqualTo(NOW);
        assertThat(store.listByOrganization("org-anom")).hasSize(1);
    }
}
