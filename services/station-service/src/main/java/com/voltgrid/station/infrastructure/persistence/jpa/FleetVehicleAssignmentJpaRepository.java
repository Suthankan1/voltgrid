package com.voltgrid.station.infrastructure.persistence.jpa;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface FleetVehicleAssignmentJpaRepository extends JpaRepository<FleetVehicleAssignmentEntity, String> {

    List<FleetVehicleAssignmentEntity> findByFleetIdOrderByEffectiveFromDesc(String fleetId);
}
