package com.voltgrid.station.infrastructure.persistence.jpa;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface StationEvseJpaRepository extends JpaRepository<StationEvseEntity, StationEvseId> {
    List<StationEvseEntity> findByIdStationId(String stationId);
}
