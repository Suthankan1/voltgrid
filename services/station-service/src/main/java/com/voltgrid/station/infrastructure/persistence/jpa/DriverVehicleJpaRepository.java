package com.voltgrid.station.infrastructure.persistence.jpa;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface DriverVehicleJpaRepository extends JpaRepository<DriverVehicleEntity, String> {

    List<DriverVehicleEntity> findByOrganizationIdAndDriverSubjectIdAndStatusOrderByDisplayNameAscIdAsc(
            String organizationId,
            String driverSubjectId,
            String status
    );
}
