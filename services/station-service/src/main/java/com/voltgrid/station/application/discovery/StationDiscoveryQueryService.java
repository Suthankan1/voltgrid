package com.voltgrid.station.application.discovery;

import com.voltgrid.station.application.PageBounds;
import com.voltgrid.station.application.PageResult;
import com.voltgrid.station.domain.ConnectorStatus;
import com.voltgrid.station.domain.discovery.DiscoveredSite;
import com.voltgrid.station.domain.discovery.DiscoveryAvailability;
import com.voltgrid.station.domain.discovery.DiscoveryConnectorCandidate;
import com.voltgrid.station.domain.discovery.DiscoveryFilters;
import com.voltgrid.station.domain.discovery.DiscoverySiteCandidate;
import com.voltgrid.station.domain.discovery.DiscoveryViewport;
import com.voltgrid.station.domain.discovery.MapProviderMode;
import com.voltgrid.station.domain.freshness.StatusFreshness;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/**
 * DRV-02 list/discovery foundation. Licensed map tiles stay DISABLED.
 * Unknown/missing coordinates are omitted (never invented). STALE/UNKNOWN are not definitive availability.
 */
@Service
public class StationDiscoveryQueryService {

    /** @deprecated Prefer {@link PageBounds#MAX_PAGE_SIZE}; retained for callers. */
    public static final int MAX_PAGE_SIZE = PageBounds.MAX_PAGE_SIZE;
    public static final MapProviderMode MAP_PROVIDER_MODE = MapProviderMode.DISABLED;

    public PageResult<DiscoveredSite> discover(
            List<DiscoverySiteCandidate> candidates,
            DiscoveryViewport viewport,
            DiscoveryFilters filters,
            int page,
            int size
    ) {
        Objects.requireNonNull(candidates, "candidates");
        Objects.requireNonNull(viewport, "viewport");
        Objects.requireNonNull(filters, "filters");
        int boundedPage = PageBounds.requirePage(page);
        int boundedSize = PageBounds.requirePageSize(size);

        List<DiscoveredSite> matched = new ArrayList<>();
        for (DiscoverySiteCandidate candidate : candidates) {
            if (!"ACTIVE".equalsIgnoreCase(candidate.siteStatus())) {
                continue; // private/inactive sites never appear
            }
            if (!candidate.hasKnownCoordinates()) {
                continue; // no fabricated pins
            }
            if (!viewport.contains(candidate.latitude(), candidate.longitude())) {
                continue;
            }
            if (filters.accessibilityStatus() != null
                    && !filters.accessibilityStatus().equalsIgnoreCase(candidate.accessibilityStatus())) {
                continue;
            }

            List<DiscoveryConnectorCandidate> connectors = candidate.connectors().stream()
                    .filter(connector -> matchesConnectorFilters(connector, filters))
                    .toList();
            if (connectors.isEmpty()) {
                continue;
            }
            if (filters.requireDefinitiveAvailability()
                    && connectors.stream().noneMatch(this::isDefinitivelyAvailable)) {
                continue;
            }

            matched.add(new DiscoveredSite(
                    candidate.siteId(),
                    candidate.organizationId(),
                    candidate.name(),
                    candidate.latitude(),
                    candidate.longitude(),
                    candidate.accessibilityStatus(),
                    summarizeAvailability(connectors),
                    connectors,
                    true
            ));
        }

        matched.sort(Comparator.comparing(DiscoveredSite::siteId));
        long total = matched.size();
        int from = Math.min(boundedPage * boundedSize, matched.size());
        int to = Math.min(from + boundedSize, matched.size());
        List<DiscoveredSite> pageContent = matched.subList(from, to);
        int totalPages = total == 0 ? 0 : (int) Math.ceil((double) total / boundedSize);
        boolean hasNext = boundedPage + 1 < totalPages;
        return new PageResult<>(pageContent, boundedPage, boundedSize, total, totalPages, hasNext);
    }

    public MapProviderMode mapProviderMode() {
        return MAP_PROVIDER_MODE;
    }

    private boolean matchesConnectorFilters(DiscoveryConnectorCandidate connector, DiscoveryFilters filters) {
        if (filters.powerType() != null
                && (connector.powerType() == null
                || !filters.powerType().equalsIgnoreCase(connector.powerType()))) {
            return false;
        }
        if (filters.connectorStandard() != null
                && (connector.connectorStandard() == null
                || !filters.connectorStandard().equalsIgnoreCase(connector.connectorStandard()))) {
            return false;
        }
        if (filters.minRatedPowerKw() != null
                && (connector.ratedPowerKw() == null
                || connector.ratedPowerKw().compareTo(filters.minRatedPowerKw()) < 0)) {
            return false;
        }
        return true;
    }

    private boolean isDefinitivelyAvailable(DiscoveryConnectorCandidate connector) {
        return connector.status() == ConnectorStatus.AVAILABLE
                && connector.freshness() == StatusFreshness.FRESH;
    }

    private DiscoveryAvailability summarizeAvailability(List<DiscoveryConnectorCandidate> connectors) {
        boolean anyDefinitive = connectors.stream().anyMatch(this::isDefinitivelyAvailable);
        if (anyDefinitive) {
            return DiscoveryAvailability.DEFINITIVELY_AVAILABLE;
        }
        boolean anyFreshOccupied = connectors.stream().anyMatch(c ->
                c.freshness() == StatusFreshness.FRESH && c.status() != ConnectorStatus.AVAILABLE);
        if (anyFreshOccupied) {
            return DiscoveryAvailability.OCCUPIED_OR_UNAVAILABLE;
        }
        boolean anyStale = connectors.stream().anyMatch(c -> c.freshness() == StatusFreshness.STALE);
        if (anyStale) {
            return DiscoveryAvailability.STALE;
        }
        return DiscoveryAvailability.UNKNOWN;
    }
}
