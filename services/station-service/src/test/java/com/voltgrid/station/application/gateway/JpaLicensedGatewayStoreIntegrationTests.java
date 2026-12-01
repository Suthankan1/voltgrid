package com.voltgrid.station.application.gateway;

import com.voltgrid.station.domain.gateway.GatewayIntentStatus;
import com.voltgrid.station.domain.gateway.GatewayLiveMode;
import com.voltgrid.station.domain.gateway.GatewayPaymentOption;
import com.voltgrid.station.infrastructure.persistence.jpa.JpaLicensedGatewayStore;
import com.voltgrid.station.infrastructure.persistence.jpa.LicensedGatewayPaymentIntentJpaRepository;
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
class JpaLicensedGatewayStoreIntegrationTests {

    private static final Instant NOW = Instant.parse("2026-12-01T14:00:00Z");

    @Autowired
    private JpaLicensedGatewayStore store;

    @Autowired
    private LicensedGatewayPaymentIntentJpaRepository repository;

    @BeforeEach
    void clean() {
        repository.deleteAll();
    }

    @Test
    void productionBeanIsJpaNotInMemory() {
        assertThat(store).isInstanceOf(JpaLicensedGatewayStore.class);
        assertThat(store).isNotInstanceOf(InMemoryLicensedGatewayStore.class);
    }

    @Test
    void sandboxIntentSurvivesReloadAndKeepsLiveCaptureDisabled() {
        LicensedGatewayService service = new LicensedGatewayService(
                store,
                Clock.fixed(NOW, ZoneOffset.UTC)
        );
        assertThat(service.liveMode()).isEqualTo(GatewayLiveMode.DISABLED);
        assertThat(service.mayCallLiveProvider()).isFalse();

        var created = service.createSandboxIntent(
                "org_voltgrid_default",
                "idem-jpa-1",
                "sess-jpa-1",
                GatewayPaymentOption.HOSTED_CARD_CHECKOUT,
                new BigDecimal("250.50"),
                Duration.ofMinutes(10)
        );
        assertThat(created.status()).isEqualTo(GatewayIntentStatus.CREATED_SANDBOX);
        assertThat(created.liveCaptureAuthorized()).isFalse();

        var reloaded = store.findById(created.id()).orElseThrow();
        assertThat(reloaded.idempotencyKey()).isEqualTo("idem-jpa-1");
        assertThat(reloaded.amountLkr()).isEqualByComparingTo("250.50");
        assertThat(reloaded.organizationId()).isEqualTo("org_voltgrid_default");

        var pending = service.markPending(created.id());
        assertThat(pending.status()).isEqualTo(GatewayIntentStatus.PENDING_SANDBOX);
        assertThat(store.findByIdempotencyKey("org_voltgrid_default", "idem-jpa-1"))
                .get()
                .extracting(i -> i.status())
                .isEqualTo(GatewayIntentStatus.PENDING_SANDBOX);
    }
}
