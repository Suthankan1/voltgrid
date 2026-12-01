package com.voltgrid.station.application.load;

import com.voltgrid.station.domain.load.SolarBessDispatchMode;
import com.voltgrid.station.domain.load.SolarBessPlanStatus;
import com.voltgrid.station.domain.load.TelemetryFreshness;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SolarBessServiceTests {

    private static final Instant NOW = Instant.parse("2026-12-01T08:00:00Z");
    private static final Clock CLOCK = Clock.fixed(NOW, ZoneOffset.UTC);

    private SolarBessService service;
    private InMemorySolarBessStore store;

    @BeforeEach
    void setUp() {
        store = new InMemorySolarBessStore();
        service = new SolarBessService(store, CLOCK);
    }

    @Test
    void dispatchDisabledAndSafeFallbackOnMissingOrStaleTelemetry() {
        assertThat(service.dispatchMode()).isEqualTo(SolarBessDispatchMode.DISABLED);
        assertThat(service.mayAuthorizePartnerIntegration()).isFalse();

        var missing = service.ingestTelemetry(
                "org-a", "site-1", NOW,
                null, 5000L, 0L, 50, 10, 90, 5000, 5000, 10000, false
        );
        assertThat(missing.meterFreshness()).isEqualTo(TelemetryFreshness.MISSING);
        assertThat(missing.safeFallbackActive()).isTrue();

        var stale = service.ingestTelemetry(
                "org-a", "site-1", NOW.minusSeconds(600),
                2000L, 5000L, 0L, 50, 10, 90, 5000, 5000, 10000, false
        );
        assertThat(stale.meterFreshness()).isEqualTo(TelemetryFreshness.STALE);
        assertThat(stale.safeFallbackActive()).isTrue();

        var fallbackPlan = service.plan(missing.id(), -2000, 8000);
        assertThat(fallbackPlan.status()).isEqualTo(SolarBessPlanStatus.SAFE_FALLBACK);
        assertThat(fallbackPlan.targetBatteryPowerWatts()).isEqualTo(0);
        assertThat(fallbackPlan.liveDispatchAuthorized()).isFalse();

        assertThatThrownBy(() -> service.dispatchLiveSetpoint(fallbackPlan.id()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("DISABLED");
    }

    @Test
    void enforcesBatteryBoundsInverterLimitsGridCapConflictsAndOutage() {
        var fresh = service.ingestTelemetry(
                "org-a", "site-1", NOW,
                3000L, 4000L, 0L, 50, 20, 80, 3000, 3000, 5000, false
        );
        assertThat(fresh.safeFallbackActive()).isFalse();
        assertThat(fresh.telemetryCompleteAndFresh()).isTrue();

        var optimized = service.plan(fresh.id(), -2000, 6000);
        assertThat(optimized.status()).isEqualTo(SolarBessPlanStatus.OPTIMIZED_SHADOW);
        assertThat(optimized.targetBatteryPowerWatts()).isEqualTo(-2000);
        assertThat(optimized.respectsGridImportCap()).isTrue();

        var inverterReject = service.plan(fresh.id(), -9000, 6000);
        assertThat(inverterReject.status()).isEqualTo(SolarBessPlanStatus.REJECTED);
        assertThat(inverterReject.rationale()).containsIgnoringCase("inverter");

        var highSoc = service.ingestTelemetry(
                "org-a", "site-1", NOW,
                1000L, 2000L, 0L, 80, 20, 80, 3000, 3000, 5000, false
        );
        var chargeBlocked = service.plan(highSoc.id(), 1000, 2000);
        assertThat(chargeBlocked.status()).isEqualTo(SolarBessPlanStatus.REJECTED);
        assertThat(chargeBlocked.rationale()).containsIgnoringCase("max SoC");

        var conflict = service.plan(fresh.id(), -1000, 5000);
        assertThat(conflict.status()).isEqualTo(SolarBessPlanStatus.OPTIMIZED_SHADOW);
        assertThat(store.findPlan(optimized.id())).get()
                .extracting(p -> p.status())
                .isEqualTo(SolarBessPlanStatus.SUPERSEDED);

        var outage = service.ingestTelemetry(
                "org-a", "site-1", NOW,
                0L, 0L, 0L, 50, 20, 80, 3000, 3000, 5000, true
        );
        assertThat(outage.safeFallbackActive()).isTrue();
        assertThat(service.plan(outage.id(), -2000, 4000).status())
                .isEqualTo(SolarBessPlanStatus.SAFE_FALLBACK);
    }
}
