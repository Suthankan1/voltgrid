package com.voltgrid.station.application.lankaqr;

import com.voltgrid.station.domain.lankaqr.LankaQrCaptureMode;
import com.voltgrid.station.domain.lankaqr.LankaQrIntentStatus;
import com.voltgrid.station.infrastructure.persistence.jpa.JpaLankaQrStore;
import com.voltgrid.station.infrastructure.persistence.jpa.LankaQrPaymentIntentJpaRepository;
import com.voltgrid.station.support.PostgresTestConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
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
class JpaLankaQrStoreIntegrationTests {

    private static final Instant NOW = Instant.parse("2026-12-01T17:50:00Z");
    private static final String ORG = "org_voltgrid_default";

    @Autowired
    private JpaLankaQrStore store;

    @Autowired
    private LankaQrPaymentIntentJpaRepository repository;

    @BeforeEach
    void clean() {
        repository.deleteAll();
    }

    @Test
    void productionBeanIsJpaNotInMemory() {
        assertThat(store).isInstanceOf(JpaLankaQrStore.class);
        assertThat(store).isNotInstanceOf(InMemoryLankaQrStore.class);
    }

    @Test
    void sandboxIntentSurvivesReloadWithCaptureDisabled() {
        LankaQrService service = new LankaQrService(store, Clock.fixed(NOW, ZoneOffset.UTC));
        assertThat(service.captureMode()).isEqualTo(LankaQrCaptureMode.DISABLED);

        var intent = service.createSandboxIntent(
                ORG,
                "order-lqr-1",
                "session-42",
                new BigDecimal("1250.00"),
                Duration.ofMinutes(15)
        );
        assertThat(intent.status()).isEqualTo(LankaQrIntentStatus.CREATED_SANDBOX);
        assertThat(intent.liveCaptureAuthorized()).isFalse();

        var reloaded = store.findByOrderReference(ORG, "order-lqr-1").orElseThrow();
        assertThat(reloaded.amountLkr()).isEqualByComparingTo("1250.00");
        assertThat(reloaded.disclosureNote()).contains("DISABLED");

        assertThatThrownBy(() -> service.captureLive(intent.id()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("DISABLED");
    }
}
