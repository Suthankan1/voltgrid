package com.voltgrid.station.api.graphql;

import com.voltgrid.station.domain.routing.RoutePlanStop;
import com.voltgrid.station.domain.routing.RouteStopFreshness;

public record RoutePlanStopView(
        String id,
        int sequenceNo,
        String stationId,
        String stopLat,
        String stopLon,
        RouteStopFreshness freshnessStatus,
        Integer estimatedStopMinutes
) {
    public static RoutePlanStopView from(RoutePlanStop stop) {
        return new RoutePlanStopView(
                stop.id(),
                stop.sequenceNo(),
                stop.stationId(),
                stop.stopLat().toPlainString(),
                stop.stopLon().toPlainString(),
                stop.freshnessStatus(),
                stop.estimatedStopMinutes()
        );
    }
}
