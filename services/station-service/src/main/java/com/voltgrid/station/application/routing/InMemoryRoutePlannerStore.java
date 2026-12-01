package com.voltgrid.station.application.routing;

import com.voltgrid.station.domain.routing.RoutePlanRequest;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

@Component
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
