package com.voltgrid.station.application.wallet;

import com.voltgrid.station.domain.wallet.WalletLiveMode;
import com.voltgrid.station.infrastructure.persistence.jpa.JpaWalletStore;
import com.voltgrid.station.infrastructure.persistence.jpa.WalletAccountJpaRepository;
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
class JpaWalletStoreIntegrationTests {

    private static final Instant NOW = Instant.parse("2026-12-01T17:15:00Z");
    private static final String ORG = "org_voltgrid_default";

    @Autowired
    private JpaWalletStore store;

    @Autowired
    private WalletAccountJpaRepository repository;

    @BeforeEach
    void clean() {
        repository.deleteAll();
    }

    @Test
    void productionBeanIsJpaNotInMemory() {
        assertThat(store).isInstanceOf(JpaWalletStore.class);
        assertThat(store).isNotInstanceOf(InMemoryWalletStore.class);
    }

    @Test
    void openCreditHoldSurviveReloadWithLiveDisabled() {
        WalletService service = new WalletService(store, Clock.fixed(NOW, ZoneOffset.UTC));
        assertThat(service.liveMode()).isEqualTo(WalletLiveMode.DISABLED);

        var opened = service.openSandboxAccount(ORG, "driver-wallet-1");
        assertThat(opened.liveMoneyMovementAuthorized()).isFalse();

        var credited = service.creditSandbox(opened.id(), new BigDecimal("100.00"), "idem-wallet-1");
        assertThat(credited.availableBalanceLkr()).isEqualByComparingTo("100.00");

        var held = service.holdForSession(opened.id(), new BigDecimal("40.00"));
        assertThat(held.availableBalanceLkr()).isEqualByComparingTo("60.00");
        assertThat(held.heldBalanceLkr()).isEqualByComparingTo("40.00");

        var reloaded = store.findByOwner(ORG, "driver-wallet-1").orElseThrow();
        assertThat(reloaded.heldBalanceLkr()).isEqualByComparingTo("40.00");
        assertThat(reloaded.note()).contains("DISABLED");

        assertThatThrownBy(() -> service.captureLive(opened.id(), new BigDecimal("10.00")))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("DISABLED");
    }
}
