package com.voltgrid.station.application.vehicle;

import com.voltgrid.station.domain.vehicle.DriverVehicle;
import com.voltgrid.station.domain.vehicle.DriverVehicleStatus;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Unit-test / local-fixture store only. Production uses {@code JpaDriverVehicleStore}.
 */
public class InMemoryDriverVehicleStore implements DriverVehicleStore {

    private final Map<String, DriverVehicle> byId = new ConcurrentHashMap<>();

    @Override
    public DriverVehicle save(DriverVehicle vehicle) {
        byId.put(vehicle.id(), vehicle);
        return vehicle;
    }

    @Override
    public Optional<DriverVehicle> findById(String vehicleId) {
        return Optional.ofNullable(byId.get(vehicleId));
    }

    @Override
    public List<DriverVehicle> listActiveByDriver(String organizationId, String driverSubjectId) {
        List<DriverVehicle> result = new ArrayList<>();
        for (DriverVehicle vehicle : byId.values()) {
            if (vehicle.organizationId().equals(organizationId)
                    && vehicle.driverSubjectId().equals(driverSubjectId)
                    && vehicle.status() == DriverVehicleStatus.ACTIVE) {
                result.add(vehicle);
            }
        }
        result.sort(Comparator.comparing(DriverVehicle::displayName).thenComparing(DriverVehicle::id));
        return result;
    }
}
