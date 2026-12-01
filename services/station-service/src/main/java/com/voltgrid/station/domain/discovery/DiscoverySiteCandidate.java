package com.voltgrid.station.domain.discovery;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;

public record DiscoverySiteCandidate(
        String siteId,
        String organizationId,
        String name,
        String siteStatus,
        BigDecimal latitude,
        BigDecimal longitude,
        String accessibilityStatus,
        List<DiscoveryConnectorCandidate> connectors
) {
    public DiscoverySiteCandidate {
        Objects.requireNonNull(siteId, "siteId");
        Objects.requireNonNull(organizationId, "organizationId");
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(siteStatus, "siteStatus");
        Objects.requireNonNull(accessibilityStatus, "accessibilityStatus");
        Objects.requireNonNull(connectors, "connectors");
        connectors = List.copyOf(connectors);
    }

    public boolean hasKnownCoordinates() {
        return latitude != null && longitude != null;
    }
}
