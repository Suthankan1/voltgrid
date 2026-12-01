package com.voltgrid.station.infrastructure.persistence.jpa;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface MicromobilityEvseCapabilityJpaRepository
        extends JpaRepository<MicromobilityEvseCapabilityEntity, String> {

    List<MicromobilityEvseCapabilityEntity> findByStationIdAndEvseIdAndStatus(
            String stationId,
            int evseId,
            String status
    );
}
