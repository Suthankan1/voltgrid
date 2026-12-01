package com.voltgrid.station.application.fleet;

import com.voltgrid.station.domain.fleet.Fleet;
import com.voltgrid.station.domain.fleet.FleetFinanceViewMode;
import com.voltgrid.station.domain.fleet.FleetStatus;
import com.voltgrid.station.domain.fleet.FleetVehicleAssignment;
import com.voltgrid.station.domain.fleet.VehicleReadinessFreshness;
import com.voltgrid.station.domain.fleet.VehicleReadinessSnapshot;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * FLT-01 fleet/depot portal foundation.
 * Cross-fleet isolation; assignment history immutable; readiness never guessed; finance DISABLED.
 */
@Service
public class FleetPortalService {

    public static final FleetFinanceViewMode FINANCE_VIEW_MODE = FleetFinanceViewMode.DISABLED;
    public static final Duration READINESS_STALE_AFTER = Duration.ofMinutes(30);

    private final FleetStore store;
    private final Clock clock;

    public FleetPortalService(FleetStore store, Clock clock) {
        this.store = store;
        this.clock = clock;
    }

    public FleetFinanceViewMode financeViewMode() {
        return FINANCE_VIEW_MODE;
    }

    public Fleet createFleet(String organizationId, String name) {
        requireNonBlank(organizationId, "organizationId");
        requireNonBlank(name, "name");
        Instant now = clock.instant();
        Fleet fleet = new Fleet(
                "flt_" + UUID.randomUUID().toString().replace("-", ""),
                organizationId.trim(),
                name.trim(),
                FleetStatus.ACTIVE,
                now,
                now
        );
        return store.saveFleet(fleet);
    }

    public Fleet requireFleetInOrg(String organizationId, String fleetId) {
        Fleet fleet = store.findFleet(fleetId)
                .orElseThrow(() -> new FleetAccessDeniedException("Fleet not found"));
        if (!fleet.organizationId().equals(organizationId) || fleet.status() != FleetStatus.ACTIVE) {
            throw new FleetAccessDeniedException("Fleet not in organization or not active");
        }
        return fleet;
    }

    public List<Fleet> listFleets(String organizationId) {
        return store.listFleetsByOrg(organizationId);
    }

    public FleetVehicleAssignment assignVehicle(
            String organizationId,
            String fleetId,
            String vehicleId,
            String driverSubjectId,
            String depotId
    ) {
        requireFleetInOrg(organizationId, fleetId);
        requireNonBlank(vehicleId, "vehicleId");
        Instant now = clock.instant();

        store.findActiveAssignment(fleetId, vehicleId, now).ifPresent(active -> {
            FleetVehicleAssignment closed = new FleetVehicleAssignment(
                    active.id(),
                    active.organizationId(),
                    active.fleetId(),
                    active.vehicleId(),
                    active.driverSubjectId(),
                    active.depotId(),
                    active.effectiveFrom(),
                    now,
                    active.createdAt()
            );
            store.saveAssignment(closed);
        });

        // Also close the same vehicle in other fleets in this org (duplicate vehicle prevention across fleets).
        for (Fleet other : store.listFleetsByOrg(organizationId)) {
            if (other.id().equals(fleetId)) {
                continue;
            }
            store.findActiveAssignment(other.id(), vehicleId, now).ifPresent(active -> {
                store.saveAssignment(new FleetVehicleAssignment(
                        active.id(), active.organizationId(), active.fleetId(), active.vehicleId(),
                        active.driverSubjectId(), active.depotId(), active.effectiveFrom(), now, active.createdAt()
                ));
            });
        }

        FleetVehicleAssignment created = new FleetVehicleAssignment(
                "fva_" + UUID.randomUUID().toString().replace("-", ""),
                organizationId.trim(),
                fleetId,
                vehicleId.trim(),
                blankToNull(driverSubjectId),
                blankToNull(depotId),
                now,
                null,
                now
        );
        return store.saveAssignment(created);
    }

    public List<FleetVehicleAssignment> assignmentHistory(String organizationId, String fleetId) {
        requireFleetInOrg(organizationId, fleetId);
        return store.listAssignments(fleetId);
    }

    public VehicleReadinessSnapshot readiness(
            String organizationId,
            String fleetId,
            String vehicleId,
            TelemetrySample telemetry
    ) {
        requireFleetInOrg(organizationId, fleetId);
        Instant now = clock.instant();
        if (store.findActiveAssignment(fleetId, vehicleId, now).isEmpty()) {
            throw new FleetAccessDeniedException("Vehicle not actively assigned to fleet");
        }
        if (telemetry == null || telemetry.stateOfChargePercent() == null || telemetry.observedAt() == null) {
            return new VehicleReadinessSnapshot(
                    fleetId, vehicleId, VehicleReadinessFreshness.MISSING, null, null,
                    "No telemetry; readiness not claimed"
            );
        }
        Duration age = Duration.between(telemetry.observedAt(), now);
        if (age.compareTo(READINESS_STALE_AFTER) > 0) {
            return new VehicleReadinessSnapshot(
                    fleetId, vehicleId, VehicleReadinessFreshness.STALE,
                    telemetry.stateOfChargePercent(), telemetry.observedAt(),
                    "Telemetry stale; readiness not claimed"
            );
        }
        return new VehicleReadinessSnapshot(
                fleetId, vehicleId, VehicleReadinessFreshness.FRESH,
                telemetry.stateOfChargePercent(), telemetry.observedAt(),
                "Telemetry-backed readiness"
        );
    }

    public Map<String, Object> financeView(String organizationId, String fleetId) {
        requireFleetInOrg(organizationId, fleetId);
        if (FINANCE_VIEW_MODE == FleetFinanceViewMode.DISABLED) {
            throw new FleetFinanceDisabledException(FINANCE_VIEW_MODE);
        }
        throw new IllegalStateException("fleet finance must stay DISABLED in this foundation");
    }

    public record TelemetrySample(BigDecimal stateOfChargePercent, Instant observedAt) {}

    private static String blankToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }

    private static void requireNonBlank(String value, String name) {
        Objects.requireNonNull(value, name);
        if (value.isBlank()) {
            throw new IllegalArgumentException(name + " must not be blank");
        }
    }
}
