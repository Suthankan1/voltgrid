package com.voltgrid.station.api.graphql;

public record AssignFleetVehicleInput(
        String organizationId,
        String fleetId,
        String vehicleId,
        String driverSubjectId,
        String depotId
) {
}
