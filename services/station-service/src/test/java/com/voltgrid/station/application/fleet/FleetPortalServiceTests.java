package com.voltgrid.station.application.fleet;

import com.voltgrid.station.domain.fleet.FleetFinanceViewMode;
import com.voltgrid.station.domain.fleet.VehicleReadinessFreshness;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class FleetPortalServiceTests {

    private static final Instant NOW = Instant.parse("2026-12-01T07:00:00Z");
    private static final Clock CLOCK = Clock.fixed(NOW, ZoneOffset.UTC);

    private FleetPortalService portal;

    @BeforeEach
    void setUp() {
        portal = new FleetPortalService(new InMemoryFleetStore(), CLOCK);
    }

    @Test
    void crossFleetIsolationAndHistoricalAssignmentImmutability() {
        var fleetA = portal.createFleet("org-a", "Fleet A");
        var fleetB = portal.createFleet("org-b", "Fleet B");

        var first = portal.assignVehicle("org-a", fleetA.id(), "veh-1", "driver-1", null);
        assertThat(first.driverSubjectId()).isEqualTo("driver-1");

        var reassigned = portal.assignVehicle("org-a", fleetA.id(), "veh-1", "driver-2", null);
        assertThat(reassigned.driverSubjectId()).isEqualTo("driver-2");

        var history = portal.assignmentHistory("org-a", fleetA.id());
        assertThat(history).hasSize(2);
        assertThat(history.stream().filter(a -> a.id().equals(first.id())).findFirst())
                .get()
                .satisfies(closed -> {
                    assertThat(closed.driverSubjectId()).isEqualTo("driver-1");
                    assertThat(closed.effectiveTo()).isEqualTo(NOW);
                });

        assertThatThrownBy(() -> portal.requireFleetInOrg("org-a", fleetB.id()))
                .isInstanceOf(FleetAccessDeniedException.class);
        assertThatThrownBy(() -> portal.assignmentHistory("org-a", fleetB.id()))
                .isInstanceOf(FleetAccessDeniedException.class);
    }

    @Test
    void duplicateVehicleMovesAcrossFleetsInSameOrg() {
        var fleet1 = portal.createFleet("org-a", "North");
        var fleet2 = portal.createFleet("org-a", "South");
        portal.assignVehicle("org-a", fleet1.id(), "veh-9", "driver-a", null);
        portal.assignVehicle("org-a", fleet2.id(), "veh-9", "driver-b", null);

        assertThat(portal.assignmentHistory("org-a", fleet1.id()).stream()
                .filter(a -> a.isActiveAt(NOW))).isEmpty();
        assertThat(portal.assignmentHistory("org-a", fleet2.id()).stream()
                .filter(a -> a.isActiveAt(NOW))).hasSize(1);
    }

    @Test
    void missingTelemetryDoesNotInventReadinessAndFinanceStaysDisabled() {
        assertThat(portal.financeViewMode()).isEqualTo(FleetFinanceViewMode.DISABLED);
        var fleet = portal.createFleet("org-a", "Fleet");
        portal.assignVehicle("org-a", fleet.id(), "veh-1", "driver-1", null);

        var missing = portal.readiness("org-a", fleet.id(), "veh-1", null);
        assertThat(missing.freshness()).isEqualTo(VehicleReadinessFreshness.MISSING);
        assertThat(missing.stateOfChargePercent()).isNull();
        assertThat(missing.note()).contains("readiness not claimed");

        var stale = portal.readiness(
                "org-a", fleet.id(), "veh-1",
                new FleetPortalService.TelemetrySample(new BigDecimal("55.0"), NOW.minusSeconds(3600))
        );
        assertThat(stale.freshness()).isEqualTo(VehicleReadinessFreshness.STALE);

        var fresh = portal.readiness(
                "org-a", fleet.id(), "veh-1",
                new FleetPortalService.TelemetrySample(new BigDecimal("80.0"), NOW.minusSeconds(60))
        );
        assertThat(fresh.freshness()).isEqualTo(VehicleReadinessFreshness.FRESH);
        assertThat(fresh.stateOfChargePercent()).isEqualByComparingTo("80.0");

        assertThatThrownBy(() -> portal.financeView("org-a", fleet.id()))
                .isInstanceOf(FleetFinanceDisabledException.class);
        assertThatThrownBy(() -> portal.readiness("org-a", fleet.id(), "veh-missing", null))
                .isInstanceOf(FleetAccessDeniedException.class);
    }
}
