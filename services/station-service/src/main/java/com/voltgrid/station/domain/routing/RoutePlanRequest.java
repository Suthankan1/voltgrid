package com.voltgrid.station.domain.routing;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Objects;

public record RoutePlanRequest(
        String id,
        String organizationId,
        String driverSubjectId,
        BigDecimal originLat,
        BigDecimal originLon,
        BigDecimal destLat,
        BigDecimal destLon,
        String vehicleId,
        String connectorType,
        boolean locationConsent,
        RoutePlanStatus status,
        String uncertaintyNote,
        List<RoutePlanStop> stops,
        Instant createdAt
) {
    public RoutePlanRequest {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(organizationId, "organizationId");
        Objects.requireNonNull(driverSubjectId, "driverSubjectId");
        Objects.requireNonNull(originLat, "originLat");
        Objects.requireNonNull(originLon, "originLon");
        Objects.requireNonNull(destLat, "destLat");
        Objects.requireNonNull(destLon, "destLon");
        Objects.requireNonNull(status, "status");
        Objects.requireNonNull(uncertaintyNote, "uncertaintyNote");
        Objects.requireNonNull(createdAt, "createdAt");
        stops = stops == null ? List.of() : List.copyOf(stops);
    }
}
