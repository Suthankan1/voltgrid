package com.voltgrid.station.infrastructure.persistence.jpa;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface FleetReimbursementPolicyJpaRepository extends JpaRepository<FleetReimbursementPolicyEntity, String> {

    List<FleetReimbursementPolicyEntity> findByFleetIdAndChargingTypeAndStatusOrderByVersionDesc(
            String fleetId,
            String chargingType,
            String status
    );
}
