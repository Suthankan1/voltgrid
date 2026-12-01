package com.voltgrid.station.domain.discovery;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;

/** List-accessible discovery hit. Coordinates are only present when known — never fabricated. */
public record DiscoveredSite(
        String siteId,
        String organizationId,
        String name,
        BigDecimal latitude,
        BigDecimal longitude,
        String accessibilityStatus,
        DiscoveryAvailability availability,
        List<DiscoveryConnectorCandidate> matchingConnectors,
        boolean listAccessible
) {
    public DiscoveredSite {
        Objects.requireNonNull(siteId, "siteId");
        Objects.requireNonNull(organizationId, "organizationId");
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(accessibilityStatus, "accessibilityStatus");
        Objects.requireNonNull(availability, "availability");
        Objects.requireNonNull(matchingConnectors, "matchingConnectors");
        if (latitude == null || longitude == null) {
            throw new IllegalArgumentException("Discovered sites require known coordinates");
        }
        matchingConnectors = List.copyOf(matchingConnectors);
        listAccessible = true;
    }
}
