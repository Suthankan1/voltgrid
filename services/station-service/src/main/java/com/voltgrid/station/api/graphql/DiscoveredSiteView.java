package com.voltgrid.station.api.graphql;

import com.voltgrid.station.domain.discovery.DiscoveredSite;

import java.math.BigDecimal;
import java.util.List;

public record DiscoveredSiteView(
        String siteId,
        String organizationId,
        String name,
        BigDecimal latitude,
        BigDecimal longitude,
        String accessibilityStatus,
        String availability,
        boolean listAccessible,
        String mapProviderMode,
        List<DiscoveredConnector> connectors
) {
    public static DiscoveredSiteView from(
            DiscoveredSite site,
            String mapProviderMode
    ) {
        return new DiscoveredSiteView(
                site.siteId(),
                site.organizationId(),
                site.name(),
                site.latitude(),
                site.longitude(),
                site.accessibilityStatus(),
                site.availability().name(),
                site.listAccessible(),
                mapProviderMode,
                site.matchingConnectors().stream().map(DiscoveredConnector::from).toList()
        );
    }
}
