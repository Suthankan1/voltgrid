package com.voltgrid.station.application.settlement;

import com.voltgrid.station.domain.settlement.RoamingExportMode;
import com.voltgrid.station.domain.settlement.SettlementScopeType;
import com.voltgrid.station.domain.settlement.SettlementSnapshotStatus;
import com.voltgrid.station.infrastructure.persistence.jpa.JpaSettlementStore;
import com.voltgrid.station.infrastructure.persistence.jpa.SettlementExportJobJpaRepository;
import com.voltgrid.station.infrastructure.persistence.jpa.SettlementPeriodSnapshotJpaRepository;
import com.voltgrid.station.support.PostgresTestConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;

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
class JpaSettlementStoreIntegrationTests {

    private static final Instant NOW = Instant.parse("2026-12-01T16:30:00Z");
    private static final String ORG = "org_voltgrid_default";

    @Autowired
    private JpaSettlementStore store;

    @Autowired
    private SettlementPeriodSnapshotJpaRepository snapshotRepository;

    @Autowired
    private SettlementExportJobJpaRepository exportRepository;

    @BeforeEach
    void clean() {
        exportRepository.deleteAll();
        snapshotRepository.deleteAll();
    }

    @Test
    void productionBeanIsJpaNotInMemory() {
        assertThat(store).isInstanceOf(JpaSettlementStore.class);
        assertThat(store).isNotInstanceOf(InMemorySettlementStore.class);
    }

    @Test
    void snapshotExportSurviveReloadWithRoamingDisabled() {
        SettlementExportService service = new SettlementExportService(
                store,
                Clock.fixed(NOW, ZoneOffset.UTC)
        );
        assertThat(service.roamingExportMode()).isEqualTo(RoamingExportMode.DISABLED);

        var snapshot = service.createSnapshot(
                ORG,
                SettlementScopeType.CPO,
                null,
                NOW.minusSeconds(86_400),
                NOW,
                List.of(
                        new SettlementExportService.LedgerSourceLine("sess-1", 10_000, 1_000, 200),
                        new SettlementExportService.LedgerSourceLine("  ", 999, 0, 0)
                )
        );
        assertThat(snapshot.netMinor()).isEqualTo(8_800);
        assertThat(snapshot.missingSourceCount()).isEqualTo(1);

        var closed = service.closeSnapshot(ORG, snapshot.id());
        assertThat(closed.status()).isEqualTo(SettlementSnapshotStatus.CLOSED);
        assertThat(store.findSnapshot(snapshot.id()).orElseThrow().closedAt()).isEqualTo(NOW);

        var job = service.exportCsv(ORG, snapshot.id(), "admin-1");
        assertThat(job.contentSha256()).isNotBlank();
        assertThat(job.csvBody()).contains(ORG).contains("8800");
        assertThat(store.findExport(job.id()).orElseThrow().contentSha256()).isEqualTo(job.contentSha256());


        assertThatThrownBy(() -> service.createSnapshot(
                ORG,
                SettlementScopeType.ROAMING_PARTNER,
                "partner-1",
                NOW.minusSeconds(3600),
                NOW,
                List.of()
        )).isInstanceOf(RoamingExportDisabledException.class);
    }
}
