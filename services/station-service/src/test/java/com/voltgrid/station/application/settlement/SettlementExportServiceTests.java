package com.voltgrid.station.application.settlement;

import com.voltgrid.station.domain.settlement.RoamingExportMode;
import com.voltgrid.station.domain.settlement.SettlementScopeType;
import com.voltgrid.station.domain.settlement.SettlementSnapshotStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SettlementExportServiceTests {

    private static final Instant NOW = Instant.parse("2026-12-01T07:00:00Z");
    private static final Clock CLOCK = Clock.fixed(NOW, ZoneOffset.UTC);

    private SettlementExportService exports;

    @BeforeEach
    void setUp() {
        exports = new SettlementExportService(new InMemorySettlementStore(), CLOCK);
    }

    @Test
    void roamingExportStaysDisabledAndMissingSourcesAreNotInvented() {
        assertThat(exports.roamingExportMode()).isEqualTo(RoamingExportMode.DISABLED);
        assertThatThrownBy(() -> exports.createSnapshot(
                "org-a", SettlementScopeType.ROAMING_PARTNER, "partner-1",
                NOW.minusSeconds(86400), NOW,
                List.of(new SettlementExportService.LedgerSourceLine("ref-1", 1000, 0, 0))
        )).isInstanceOf(RoamingExportDisabledException.class);

        List<SettlementExportService.LedgerSourceLine> lines = new ArrayList<>();
        lines.add(new SettlementExportService.LedgerSourceLine("sess-1", 10_000, 1_000, 200));
        lines.add(new SettlementExportService.LedgerSourceLine("  ", 999, 0, 0));
        lines.add(null);
        var snapshot = exports.createSnapshot(
                "org-a", SettlementScopeType.CPO, null,
                NOW.minusSeconds(86400), NOW,
                lines
        );
        assertThat(snapshot.grossMinor()).isEqualTo(10_000);
        assertThat(snapshot.refundMinor()).isEqualTo(1_000);
        assertThat(snapshot.feeMinor()).isEqualTo(200);
        assertThat(snapshot.netMinor()).isEqualTo(8_800);
        assertThat(snapshot.sourceEntryCount()).isEqualTo(1);
        assertThat(snapshot.missingSourceCount()).isEqualTo(2);
    }

    @Test
    void tenantIsolationCloseAndCsvFormulaInjectionProtection() {
        var snapshot = exports.createSnapshot(
                "org-a", SettlementScopeType.HOST, "=CMD|site",
                NOW.minusSeconds(3600), NOW,
                List.of(new SettlementExportService.LedgerSourceLine("sess-1", 5000, 0, 100))
        );
        assertThatThrownBy(() -> exports.exportCsv("org-b", snapshot.id(), "finance-b"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Snapshot not in organization");
        assertThatThrownBy(() -> exports.closeSnapshot("org-b", snapshot.id()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Snapshot not in organization");

        var closed = exports.closeSnapshot("org-a", snapshot.id());
        assertThat(closed.status()).isEqualTo(SettlementSnapshotStatus.CLOSED);

        var job = exports.exportCsv("org-a", snapshot.id(), "finance-a");
        assertThat(job.csvBody()).contains("'=CMD|site");
        assertThat(job.contentSha256()).hasSize(64);
        assertThat(SettlementExportService.csvSafe("=1+1")).isEqualTo("'=1+1");
        assertThat(SettlementExportService.csvSafe("=HYPERLINK(\"x\")")).contains("'=");
    }
}
