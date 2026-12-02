package com.voltgrid.station.api.graphql;

import com.voltgrid.station.application.routing.RoutePlannerService;
import com.voltgrid.station.domain.routing.RoutePlanRequest;
import com.voltgrid.station.domain.routing.RoutePlanStatus;

import java.util.List;

public record RoutePlanView(
        String id,
        String organizationId,
        String driverSubjectId,
        String originLat,
        String originLon,
        String destLat,
        String destLon,
        String vehicleId,
        String connectorType,
        boolean locationConsent,
        RoutePlanStatus status,
        String uncertaintyNote,
        List<RoutePlanStopView> stops,
        boolean arrivalSocGuaranteed,
        boolean chargerAvailabilityGuaranteed,
        String createdAt
) {
    public static RoutePlanView from(RoutePlanRequest plan, RoutePlannerService service) {
        return new RoutePlanView(
                plan.id(),
                plan.organizationId(),
                plan.driverSubjectId(),
                plan.originLat().toPlainString(),
                plan.originLon().toPlainString(),
                plan.destLat().toPlainString(),
                plan.destLon().toPlainString(),
                plan.vehicleId(),
                plan.connectorType(),
                plan.locationConsent(),
                plan.status(),
                plan.uncertaintyNote(),
                plan.stops().stream().map(RoutePlanStopView::from).toList(),
                service.mayClaimGuaranteedArrivalSoc(plan),
                service.mayClaimGuaranteedChargerAvailability(plan),
                plan.createdAt().toString()
        );
    }
}
