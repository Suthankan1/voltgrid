package com.voltgrid.station.domain.discovery;

import com.voltgrid.station.domain.ConnectorStatus;
import com.voltgrid.station.domain.freshness.StatusFreshness;

import java.math.BigDecimal;
import java.util.Objects;

public record DiscoveryConnectorCandidate(
        String stationId,
        int evseId,
        int connectorId,
        ConnectorStatus status,
        StatusFreshness freshness,
        String powerType,
        String connectorStandard,
        BigDecimal ratedPowerKw
) {
    public DiscoveryConnectorCandidate {
        Objects.requireNonNull(stationId, "stationId");
        Objects.requireNonNull(status, "status");
        Objects.requireNonNull(freshness, "freshness");
        if (evseId <= 0 || connectorId <= 0) {
            throw new IllegalArgumentException("evseId and connectorId must be positive");
        }
    }
}
