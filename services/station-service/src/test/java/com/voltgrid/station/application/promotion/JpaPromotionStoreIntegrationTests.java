package com.voltgrid.station.application.promotion;

import com.voltgrid.station.domain.promotion.PromotionApplicationMode;
import com.voltgrid.station.domain.promotion.PromotionKind;
import com.voltgrid.station.domain.promotion.PromotionRuleStatus;
import com.voltgrid.station.infrastructure.persistence.jpa.JpaPromotionStore;
import com.voltgrid.station.infrastructure.persistence.jpa.PromotionRuleJpaRepository;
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
class JpaPromotionStoreIntegrationTests {

    private static final Instant NOW = Instant.parse("2026-12-01T17:20:00Z");
    private static final String ORG = "org_voltgrid_default";

    @Autowired
    private JpaPromotionStore store;

    @Autowired
    private PromotionRuleJpaRepository repository;

    @BeforeEach
    void clean() {
        repository.deleteAll();
    }

    @Test
    void productionBeanIsJpaNotInMemory() {
        assertThat(store).isInstanceOf(JpaPromotionStore.class);
        assertThat(store).isNotInstanceOf(InMemoryPromotionStore.class);
    }

    @Test
    void publishSandboxSurvivesReloadWithLiveDisabled() {
        PromotionService service = new PromotionService(store, Clock.fixed(NOW, ZoneOffset.UTC));
        assertThat(service.applicationMode()).isEqualTo(PromotionApplicationMode.DISABLED);

        var published = service.publishSandboxRule(
                ORG,
                null,
                PromotionKind.PERCENT_DISCOUNT,
                "10% off-peak discount disclosed before start",
                new BigDecimal("10.00"),
                NOW,
                NOW.plusSeconds(86_400)
        );
        assertThat(published.status()).isEqualTo(PromotionRuleStatus.PUBLISHED_SANDBOX);
        assertThat(published.liveApplicationAuthorized()).isFalse();

        var reloaded = store.findById(published.id()).orElseThrow();
        assertThat(reloaded.percentOff()).isEqualByComparingTo("10.00");
        assertThat(reloaded.note()).contains("DISABLED");

        assertThat(store.listByOrganization(ORG)).extracting(r -> r.id()).containsExactly(published.id());

        assertThatThrownBy(() -> service.applyLiveToSession(published.id(), "tx-1"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("DISABLED");
    }
}
