package com.voltgrid.station.infrastructure.persistence.jpa;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface FleetAllowanceRuleJpaRepository extends JpaRepository<FleetAllowanceRuleEntity, String> {

    List<FleetAllowanceRuleEntity> findByFleetIdAndStatusOrderByVersionDesc(String fleetId, String status);
}
