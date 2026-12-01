package com.voltgrid.station.domain;

import java.math.BigDecimal;
import java.time.Instant;

public record StationConnector(
        String stationId,
        int evseId,
        int connectorId,
        ConnectorStatus status,
        Instant statusUpdatedAt,
        String connectorStandard,
        String powerType,
        BigDecimal ratedCurrentAmps,
        BigDecimal ratedPowerKw,
        String supportedCommandsJson,
        String capabilitySource,
        Instant capabilityVerifiedAt,
        int capabilityVersion
) {
    public StationConnector(
            String stationId,
            int evseId,
            int connectorId,
            ConnectorStatus status,
            Instant statusUpdatedAt
    ) {
        this(
                stationId,
                evseId,
                connectorId,
                status,
                statusUpdatedAt,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                1
        );
    }
}
