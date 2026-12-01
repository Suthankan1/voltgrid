package com.voltgrid.station.application.roaming;

import com.voltgrid.station.domain.roaming.RoamingReconcileStatus;
import com.voltgrid.station.domain.roaming.RoamingSettlementMode;
import com.voltgrid.station.domain.settlement.RoamingExportMode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RoamingSettlementServiceTests {

    private static final Instant NOW = Instant.parse("2026-12-01T08:00:00Z");
    private static final Clock CLOCK = Clock.fixed(NOW, ZoneOffset.UTC);

    private RoamingSettlementService service;

    @BeforeEach
    void setUp() {
        service = new RoamingSettlementService(new InMemoryRoamingStore(), CLOCK);
    }

    @Test
    void settlementAndExportDisabledWithSandboxReconcile() {
        assertThat(service.settlementMode()).isEqualTo(RoamingSettlementMode.DISABLED);
        assertThat(service.exportMode()).isEqualTo(RoamingExportMode.DISABLED);
        assertThat(service.mayExportOrPayPartner()).isFalse();

        var matched = service.reconcileSandboxCdr(
                "org-a", "NL*AVA", "cdr-1", "tv-1",
                new BigDecimal("100.00"), new BigDecimal("100.00")
        );
        assertThat(matched.status()).isEqualTo(RoamingReconcileStatus.MATCHED_SANDBOX);
        assertThat(matched.liveSettlementAuthorized()).isFalse();

        var mismatch = service.reconcileSandboxCdr(
                "org-a", "NL*AVA", "cdr-2", "tv-1",
                new BigDecimal("100.00"), new BigDecimal("90.00")
        );
        assertThat(mismatch.status()).isEqualTo(RoamingReconcileStatus.MISMATCH);

        assertThatThrownBy(() -> service.settleLiveWithPartner(matched.id()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("DISABLED");
    }
}
