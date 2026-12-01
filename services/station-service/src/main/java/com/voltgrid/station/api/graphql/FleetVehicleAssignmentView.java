package com.voltgrid.station.api.graphql;

import com.voltgrid.station.domain.fleet.FleetVehicleAssignment;

public record FleetVehicleAssignmentView(
        String id,
        String organizationId,
        String fleetId,
        String vehicleId,
        String driverSubjectId,
        String depotId,
        String effectiveFrom,
        String effectiveTo,
        String createdAt
) {
    public static FleetVehicleAssignmentView from(FleetVehicleAssignment assignment) {
        return new FleetVehicleAssignmentView(
                assignment.id(),
                assignment.organizationId(),
                assignment.fleetId(),
                assignment.vehicleId(),
                assignment.driverSubjectId(),
                assignment.depotId(),
                assignment.effectiveFrom().toString(),
                assignment.effectiveTo() != null ? assignment.effectiveTo().toString() : null,
                assignment.createdAt().toString()
        );
    }
}
