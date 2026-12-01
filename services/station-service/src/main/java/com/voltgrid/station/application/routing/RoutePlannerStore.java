package com.voltgrid.station.application.routing;

import com.voltgrid.station.domain.routing.RoutePlanRequest;

import java.util.Optional;

public interface RoutePlannerStore {

    RoutePlanRequest save(RoutePlanRequest request);

    Optional<RoutePlanRequest> findById(String requestId);
}
