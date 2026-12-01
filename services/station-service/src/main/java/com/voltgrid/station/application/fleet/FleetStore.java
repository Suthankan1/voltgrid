package com.voltgrid.station.application.fleet;

import com.voltgrid.station.domain.fleet.Fleet;
import com.voltgrid.station.domain.fleet.FleetVehicleAssignment;

import java.util.List;
import java.util.Optional;

public interface FleetStore {

    Fleet saveFleet(Fleet fleet);

    Optional<Fleet> findFleet(String fleetId);

    List<Fleet> listFleetsByOrg(String organizationId);

    FleetVehicleAssignment saveAssignment(FleetVehicleAssignment assignment);

    List<FleetVehicleAssignment> listAssignments(String fleetId);

    Optional<FleetVehicleAssignment> findActiveAssignment(String fleetId, String vehicleId, java.time.Instant at);
}
