package com.voltgrid.station.api.graphql;

public record FleetVehicleReadinessInput(
        String organizationId,
        String fleetId,
        String vehicleId,
        Double stateOfChargePercent,
        String observedAt
) {
}
