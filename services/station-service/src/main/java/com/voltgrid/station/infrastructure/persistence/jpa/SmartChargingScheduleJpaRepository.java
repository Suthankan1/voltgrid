package com.voltgrid.station.infrastructure.persistence.jpa;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SmartChargingScheduleJpaRepository extends JpaRepository<SmartChargingScheduleEntity, String> {

    List<SmartChargingScheduleEntity> findBySiteIdOrderByCreatedAtAsc(String siteId);
}
