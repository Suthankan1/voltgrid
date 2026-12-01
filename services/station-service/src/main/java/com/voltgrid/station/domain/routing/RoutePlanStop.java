package com.voltgrid.station.domain.routing;

import java.math.BigDecimal;
import java.util.Objects;

public record RoutePlanStop(
        String id,
        int sequenceNo,
        String stationId,
        BigDecimal stopLat,
        BigDecimal stopLon,
        RouteStopFreshness freshnessStatus,
        Integer estimatedStopMinutes
) {
    public RoutePlanStop {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(stopLat, "stopLat");
        Objects.requireNonNull(stopLon, "stopLon");
        Objects.requireNonNull(freshnessStatus, "freshnessStatus");
        if (sequenceNo < 0) {
            throw new IllegalArgumentException("sequenceNo must be >= 0");
        }
    }
}
