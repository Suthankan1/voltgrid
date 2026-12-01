package com.voltgrid.station.infrastructure.persistence.jpa;

import org.springframework.data.jpa.repository.JpaRepository;

public interface MicromobilityVehicleProfileJpaRepository
        extends JpaRepository<MicromobilityVehicleProfileEntity, String> {
}
