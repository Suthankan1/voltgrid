package com.voltgrid.station.api.graphql;

import com.voltgrid.station.domain.fleet.VehicleReadinessFreshness;
import com.voltgrid.station.domain.fleet.VehicleReadinessSnapshot;

public record VehicleReadinessSnapshotView(
        String fleetId,
        String vehicleId,
        String freshness,
        Double stateOfChargePercent,
        String observedAt,
        String note,
        boolean readinessClaimAllowed
) {
    public static VehicleReadinessSnapshotView from(VehicleReadinessSnapshot snapshot) {
        boolean claim = snapshot.freshness() == VehicleReadinessFreshness.FRESH
                && snapshot.stateOfChargePercent() != null;
        return new VehicleReadinessSnapshotView(
                snapshot.fleetId(),
                snapshot.vehicleId(),
                snapshot.freshness().name(),
                snapshot.stateOfChargePercent() != null ? snapshot.stateOfChargePercent().doubleValue() : null,
                snapshot.observedAt() != null ? snapshot.observedAt().toString() : null,
                snapshot.note(),
                claim
        );
    }
}
