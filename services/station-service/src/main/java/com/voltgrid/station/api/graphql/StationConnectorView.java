package com.voltgrid.station.api.graphql;

import com.voltgrid.station.application.freshness.ConnectorStatusFreshnessEvaluator;
import com.voltgrid.station.domain.ConnectorStatus;
import com.voltgrid.station.domain.StationConnector;
import com.voltgrid.station.domain.freshness.StatusFreshness;

import java.math.BigDecimal;
import java.time.Instant;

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
        int capabilityVersion,
        StatusFreshness statusFreshness,
        boolean definitivelyAvailable
) {

    public static StationConnectorView from(
            StationConnector connector,
            ConnectorStatusFreshnessEvaluator freshnessEvaluator,
            Instant now
    ) {
        StatusFreshness freshness = freshnessEvaluator.evaluate(connector.statusUpdatedAt(), now);
        return new StationConnectorView(
                connector.evseId(),
                connector.connectorId(),
                connector.status(),
                connector.statusUpdatedAt() == null ? null : connector.statusUpdatedAt().toString(),
                connector.connectorStandard(),
                connector.powerType(),
                connector.ratedCurrentAmps(),
                connector.ratedPowerKw(),
                connector.supportedCommandsJson(),
                connector.capabilitySource(),
                connector.capabilityVerifiedAt() == null
                        ? null
                        : connector.capabilityVerifiedAt().toString(),
                connector.capabilityVersion(),
                freshness,
                freshnessEvaluator.isDefinitivelyAvailable(connector.status(), freshness)
        );
    }
}
