package com.voltgrid.station.api.graphql;

import com.voltgrid.station.domain.discovery.DiscoveryConnectorCandidate;

import java.math.BigDecimal;

public record DiscoveredConnector(
        String stationId,
        int evseId,
        int connectorId,
        String status,
        String freshness,
        String powerType,
        String connectorStandard,
        BigDecimal ratedPowerKw
) {
    public static DiscoveredConnector from(DiscoveryConnectorCandidate connector) {
        return new DiscoveredConnector(
                connector.stationId(),
                connector.evseId(),
                connector.connectorId(),
                connector.status().name(),
                connector.freshness().name(),
                connector.powerType(),
                connector.connectorStandard(),
                connector.ratedPowerKw()
        );
    }
}
