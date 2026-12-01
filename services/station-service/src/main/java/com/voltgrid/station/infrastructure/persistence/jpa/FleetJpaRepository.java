package com.voltgrid.station.infrastructure.persistence.jpa;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface FleetJpaRepository extends JpaRepository<FleetEntity, String> {

    List<FleetEntity> findByOrganizationIdAndStatusOrderByNameAsc(String organizationId, String status);
}
