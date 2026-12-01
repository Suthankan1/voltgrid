package com.voltgrid.station.application.vehicle;

import com.voltgrid.station.domain.vehicle.DriverVehicle;

import java.util.List;
import java.util.Optional;

public interface DriverVehicleStore {

    DriverVehicle save(DriverVehicle vehicle);

    Optional<DriverVehicle> findById(String vehicleId);

    List<DriverVehicle> listActiveByDriver(String organizationId, String driverSubjectId);
}
