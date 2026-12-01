package com.voltgrid.station.api.graphql;

import com.voltgrid.station.domain.ConnectorStatus;
import com.voltgrid.station.domain.StationConnector;

import java.math.BigDecimal;

public record StationConnectorView(
        int evseId,
        int connectorId,
        ConnectorStatus status,
        String statusUpdatedAt,
        String connectorStandard,
        String powerType,
        BigDecimal ratedCurrentAmps,
        BigDecimal ratedPowerKw,
        String supportedCommandsJson,
        String capabilitySource,
        String capabilityVerifiedAt,
        int capabilityVersion
) {

    public static StationConnectorView from(
            StationConnector connector
    ) {
        return new StationConnectorView(
                connector.evseId(),
                connector.connectorId(),
                connector.status(),
                connector.statusUpdatedAt().toString(),
                connector.connectorStandard(),
                connector.powerType(),
                connector.ratedCurrentAmps(),
                connector.ratedPowerKw(),
                connector.supportedCommandsJson(),
                connector.capabilitySource(),
                connector.capabilityVerifiedAt() == null
                        ? null
                        : connector.capabilityVerifiedAt().toString(),
                connector.capabilityVersion()
        );
    }
}
