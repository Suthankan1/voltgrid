package com.voltgrid.station.application.roaming;

import com.voltgrid.station.domain.roaming.RoamingReconcileStatus;
import com.voltgrid.station.domain.roaming.RoamingSettlementMode;
import com.voltgrid.station.infrastructure.persistence.jpa.JpaRoamingStore;
import com.voltgrid.station.infrastructure.persistence.jpa.RoamingCdrReconcileRecordJpaRepository;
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
class JpaRoamingStoreIntegrationTests {

    private static final Instant NOW = Instant.parse("2026-12-01T18:00:00Z");
    private static final String ORG = "org_voltgrid_default";

    @Autowired
    private JpaRoamingStore store;

    @Autowired
    private RoamingCdrReconcileRecordJpaRepository repository;

    @BeforeEach
    void clean() {
        repository.deleteAll();
    }

    @Test
    void productionBeanIsJpaNotInMemory() {
        assertThat(store).isInstanceOf(JpaRoamingStore.class);
        assertThat(store).isNotInstanceOf(InMemoryRoamingStore.class);
    }

    @Test
    void reconcileSandboxSurvivesReloadWithSettlementDisabled() {
        RoamingSettlementService service = new RoamingSettlementService(
                store,
                Clock.fixed(NOW, ZoneOffset.UTC)
        );
        assertThat(service.settlementMode()).isEqualTo(RoamingSettlementMode.DISABLED);

        var record = service.reconcileSandboxCdr(
                ORG,
                "LK*PARTNER",
                "cdr-100",
                "tariff-v1",
                new BigDecimal("500.00"),
                new BigDecimal("500.00")
        );
        assertThat(record.status()).isEqualTo(RoamingReconcileStatus.MATCHED_SANDBOX);
        assertThat(record.liveSettlementAuthorized()).isFalse();

        var reloaded = store.findById(record.id()).orElseThrow();
        assertThat(reloaded.expectedAmountLkr()).isEqualByComparingTo("500.00");
        assertThat(reloaded.note()).contains("DISABLED");

        assertThatThrownBy(() -> service.settleLiveWithPartner(record.id()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("DISABLED");
    }
}
