package com.voltgrid.station.application.fleet;

import com.voltgrid.station.domain.fleet.Fleet;
import com.voltgrid.station.domain.fleet.FleetStatus;
import com.voltgrid.station.domain.fleet.FleetVehicleAssignment;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Unit-test / local-fixture store only. Production uses {@code JpaFleetStore}.
 */
public class InMemoryFleetStore implements FleetStore {

    private final Map<String, Fleet> fleets = new ConcurrentHashMap<>();
    private final Map<String, FleetVehicleAssignment> assignments = new ConcurrentHashMap<>();

    @Override
    public Fleet saveFleet(Fleet fleet) {
        fleets.put(fleet.id(), fleet);
        return fleet;
    }

    @Override
    public Optional<Fleet> findFleet(String fleetId) {
        return Optional.ofNullable(fleets.get(fleetId));
    }

    @Override
    public List<Fleet> listFleetsByOrg(String organizationId) {
        List<Fleet> result = new ArrayList<>();
        for (Fleet fleet : fleets.values()) {
            if (fleet.organizationId().equals(organizationId) && fleet.status() == FleetStatus.ACTIVE) {
                result.add(fleet);
            }
        }
        result.sort(Comparator.comparing(Fleet::name));
        return result;
    }

    @Override
    public FleetVehicleAssignment saveAssignment(FleetVehicleAssignment assignment) {
        assignments.put(assignment.id(), assignment);
        return assignment;
    }

    @Override
    public List<FleetVehicleAssignment> listAssignments(String fleetId) {
        List<FleetVehicleAssignment> result = new ArrayList<>();
        for (FleetVehicleAssignment assignment : assignments.values()) {
            if (assignment.fleetId().equals(fleetId)) {
                result.add(assignment);
            }
        }
        result.sort(Comparator.comparing(FleetVehicleAssignment::effectiveFrom).reversed());
        return result;
    }

    @Override
    public Optional<FleetVehicleAssignment> findActiveAssignment(String fleetId, String vehicleId, Instant at) {
        return listAssignments(fleetId).stream()
                .filter(a -> a.vehicleId().equals(vehicleId) && a.isActiveAt(at))
                .findFirst();
    }
}
