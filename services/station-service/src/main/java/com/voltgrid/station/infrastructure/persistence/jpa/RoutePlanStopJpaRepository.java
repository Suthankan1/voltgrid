package com.voltgrid.station.infrastructure.persistence.jpa;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface RoutePlanStopJpaRepository extends JpaRepository<RoutePlanStopEntity, String> {

    List<RoutePlanStopEntity> findByRouteRequestIdOrderBySequenceNoAsc(String routeRequestId);

    void deleteByRouteRequestId(String routeRequestId);
}
