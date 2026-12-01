package com.voltgrid.station.application.discovery;

import com.voltgrid.station.application.StationConnectorReader;
import com.voltgrid.station.application.StationQueryService;
import com.voltgrid.station.application.freshness.ConnectorStatusFreshnessEvaluator;
import com.voltgrid.station.domain.ChargingStation;
import com.voltgrid.station.domain.StationConnector;
import com.voltgrid.station.domain.discovery.DiscoveryConnectorCandidate;
import com.voltgrid.station.domain.discovery.DiscoverySiteCandidate;
import com.voltgrid.station.infrastructure.persistence.jpa.SiteEntity;
import com.voltgrid.station.infrastructure.persistence.jpa.SiteJpaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * DRV-02 durable catalog for discovery: ACTIVE sites with known coordinates only.
 * Builds candidates from Site + Station + Connector persistence; never invents pins.
 */
@Service
public class StationDiscoveryCatalogService {

    private final SiteJpaRepository siteRepository;
    private final StationQueryService stationQueryService;
    private final StationConnectorReader connectorReader;
    private final ConnectorStatusFreshnessEvaluator freshnessEvaluator;
    private final Clock clock;

    public StationDiscoveryCatalogService(
            SiteJpaRepository siteRepository,
            StationQueryService stationQueryService,
            StationConnectorReader connectorReader,
            ConnectorStatusFreshnessEvaluator freshnessEvaluator,
            Clock clock
    ) {
        this.siteRepository = siteRepository;
        this.stationQueryService = stationQueryService;
        this.connectorReader = connectorReader;
        this.freshnessEvaluator = freshnessEvaluator;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<DiscoverySiteCandidate> listCandidates(String organizationId) {
        Objects.requireNonNull(organizationId, "organizationId");
        List<SiteEntity> sites = siteRepository.findByOrganizationId(organizationId);
        Map<String, List<ChargingStation>> stationsBySite = stationQueryService
                .findByOrganizationId(organizationId)
                .stream()
                .filter(station -> station.siteId() != null && !station.siteId().isBlank())
                .collect(Collectors.groupingBy(ChargingStation::siteId));

        List<DiscoverySiteCandidate> candidates = new ArrayList<>();
        for (SiteEntity site : sites) {
            List<ChargingStation> stations = stationsBySite.getOrDefault(site.getId(), List.of());
            List<DiscoveryConnectorCandidate> connectors = new ArrayList<>();
            for (ChargingStation station : stations) {
                for (StationConnector connector : connectorReader.findByStationId(station.id())) {
                    connectors.add(toCandidate(connector));
                }
            }
            candidates.add(new DiscoverySiteCandidate(
                    site.getId(),
                    site.getOrganizationId(),
                    site.getName(),
                    site.getStatus() == null ? "UNKNOWN" : site.getStatus(),
                    site.getLatitude(),
                    site.getLongitude(),
                    site.getAccessibilityStatus() == null ? "UNKNOWN" : site.getAccessibilityStatus(),
                    connectors
            ));
        }
        return candidates;
    }

    private DiscoveryConnectorCandidate toCandidate(StationConnector connector) {
        return new DiscoveryConnectorCandidate(
                connector.stationId(),
                connector.evseId(),
                connector.connectorId(),
                connector.status(),
                freshnessEvaluator.evaluate(connector.statusUpdatedAt(), clock.instant()),
                connector.powerType(),
                connector.connectorStandard(),
                connector.ratedPowerKw()
        );
    }
}
