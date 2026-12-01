package com.voltgrid.station.infrastructure.persistence.jpa;

import com.voltgrid.station.application.routing.RoutePlannerStore;
import com.voltgrid.station.domain.routing.RoutePlanRequest;
import com.voltgrid.station.domain.routing.RoutePlanStatus;
import com.voltgrid.station.domain.routing.RoutePlanStop;
import com.voltgrid.station.domain.routing.RouteStopFreshness;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

/**
 * Durable DRV-07 route planner store on Flyway V44.
 * Licensed routing provider remains {@code LicensedRoutingProviderMode.DISABLED}.
 */
@Component
public class JpaRoutePlannerStore implements RoutePlannerStore {

    private final RoutePlanRequestJpaRepository requestRepository;
    private final RoutePlanStopJpaRepository stopRepository;

    public JpaRoutePlannerStore(
            RoutePlanRequestJpaRepository requestRepository,
            RoutePlanStopJpaRepository stopRepository
    ) {
        this.requestRepository = requestRepository;
        this.stopRepository = stopRepository;
    }

    @Override
    @Transactional
    public RoutePlanRequest save(RoutePlanRequest request) {
        if (requestRepository.existsById(request.id())) {
            stopRepository.deleteByRouteRequestId(request.id());
            stopRepository.flush();
        } else {
            requestRepository.saveAndFlush(fromRequest(request));
        }
        for (RoutePlanStop stop : request.stops()) {
            stopRepository.save(fromStop(request.id(), stop, request.createdAt()));
        }
        stopRepository.flush();
        return hydrate(request.id()).orElseThrow();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<RoutePlanRequest> findById(String requestId) {
        return hydrate(requestId);
    }

    private Optional<RoutePlanRequest> hydrate(String requestId) {
        return requestRepository.findById(requestId).map(entity -> toRequest(
                entity,
                stopRepository.findByRouteRequestIdOrderBySequenceNoAsc(requestId).stream()
                        .map(JpaRoutePlannerStore::toStop)
                        .toList()
        ));
    }

    private static RoutePlanRequest toRequest(RoutePlanRequestEntity entity, List<RoutePlanStop> stops) {
        return new RoutePlanRequest(
                entity.getId(),
                entity.getOrganizationId(),
                entity.getDriverSubjectId(),
                entity.getOriginLat(),
                entity.getOriginLon(),
                entity.getDestLat(),
                entity.getDestLon(),
                entity.getVehicleId(),
                entity.getConnectorType(),
                entity.isLocationConsent(),
                RoutePlanStatus.valueOf(entity.getStatus()),
                entity.getUncertaintyNote(),
                stops,
                entity.getCreatedAt()
        );
    }

    private static RoutePlanRequestEntity fromRequest(RoutePlanRequest request) {
        return new RoutePlanRequestEntity(
                request.id(),
                request.organizationId(),
                request.driverSubjectId(),
                request.originLat(),
                request.originLon(),
                request.destLat(),
                request.destLon(),
                request.vehicleId(),
                request.connectorType(),
                request.locationConsent(),
                request.status().name(),
                request.uncertaintyNote(),
                request.createdAt()
        );
    }

    private static RoutePlanStop toStop(RoutePlanStopEntity entity) {
        return new RoutePlanStop(
                entity.getId(),
                entity.getSequenceNo(),
                entity.getStationId(),
                entity.getStopLat(),
                entity.getStopLon(),
                RouteStopFreshness.valueOf(entity.getFreshnessStatus()),
                entity.getEstimatedStopMinutes()
        );
    }

    private static RoutePlanStopEntity fromStop(String requestId, RoutePlanStop stop, java.time.Instant createdAt) {
        return new RoutePlanStopEntity(
                stop.id(),
                requestId,
                stop.sequenceNo(),
                stop.stationId(),
                stop.stopLat(),
                stop.stopLon(),
                stop.freshnessStatus().name(),
                stop.estimatedStopMinutes(),
                createdAt
        );
    }
}
