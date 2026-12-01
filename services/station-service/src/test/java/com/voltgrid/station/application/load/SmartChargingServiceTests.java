package com.voltgrid.station.application.load;

import com.voltgrid.station.domain.load.SmartChargingDispatchMode;
import com.voltgrid.station.domain.load.SmartChargingScheduleStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SmartChargingServiceTests {

    private static final Instant NOW = Instant.parse("2026-12-01T08:00:00Z");
    private static final Clock CLOCK = Clock.fixed(NOW, ZoneOffset.UTC);

    private SmartChargingService service;

    @BeforeEach
    void setUp() {
        service = new SmartChargingService(new InMemorySmartChargingStore(), CLOCK);
    }

    @Test
    void dispatchDisabledAndNeverGuaranteesReadinessOrExceedsLimit() {
        assertThat(service.dispatchMode()).isEqualTo(SmartChargingDispatchMode.DISABLED);

        assertThatThrownBy(() -> service.plan(
                "org-a", "site-1", "ST-1", 1, "veh-1",
                NOW.plusSeconds(3600), 10_000, 32, 40, true
        )).isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("site limit");

        var feasible = service.plan(
                "org-a", "site-1", "ST-1", 1, "veh-1",
                NOW.plusSeconds(10 * 3600), 5_000, 32, 32, false
        );
        assertThat(feasible.status()).isEqualTo(SmartChargingScheduleStatus.FEASIBLE);
        assertThat(feasible.readinessGuaranteed()).isFalse();
        assertThat(service.mayClaimReadinessGuarantee(feasible)).isFalse();
        assertThat(feasible.feasibilityNote()).contains("not guaranteed");

        assertThatThrownBy(() -> service.dispatchLiveProfile(feasible.id()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("DISABLED");
    }

    @Test
    void marksInfeasibleDepartureAndSupportsSafeOverride() {
        var past = service.plan(
                "org-a", "site-1", "ST-1", 1, null,
                NOW.minusSeconds(60), 1000, 32, 16, true
        );
        assertThat(past.status()).isEqualTo(SmartChargingScheduleStatus.INFEASIBLE);

        var base = service.plan(
                "org-a", "site-1", "ST-1", 1, "veh-1",
                NOW.plusSeconds(8 * 3600), 50_000, 32, 16, true
        );
        assertThat(base.status()).isEqualTo(SmartChargingScheduleStatus.INFEASIBLE);

        var overridden = service.overrideWithinLimit(base.id(), 32);
        assertThat(overridden.plannedAmps()).isEqualTo(32);
        assertThatThrownBy(() -> service.overrideWithinLimit(base.id(), 64))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
