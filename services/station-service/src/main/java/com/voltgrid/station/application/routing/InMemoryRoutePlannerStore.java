package com.voltgrid.station.application.routing;

import com.voltgrid.station.domain.routing.RoutePlanRequest;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Unit-test / local-fixture store only. Production uses {@code JpaRoutePlannerStore}.
 */
public class InMemoryRoutePlannerStore implements RoutePlannerStore {

    private final Map<String, RoutePlanRequest> byId = new ConcurrentHashMap<>();

    @Override
    public RoutePlanRequest save(RoutePlanRequest request) {
        byId.put(request.id(), request);
        return request;
    }

    @Override
    public Optional<RoutePlanRequest> findById(String requestId) {
        return Optional.ofNullable(byId.get(requestId));
    }
}
