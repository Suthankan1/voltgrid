package com.voltgrid.station.api.graphql;

public record PlanRouteInput(
        String organizationId,
        String originLat,
        String originLon,
        String destLat,
        String destLon,
        String vehicleId,
        String connectorType,
        Boolean locationConsent,
        Boolean connectorCompatible,
        Boolean coverageAvailable,
        String candidateFreshness
) {
}
