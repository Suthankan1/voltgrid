package com.voltgrid.station.domain.evse;

import java.math.BigDecimal;

/**
 * Optional connector capability snapshot. Null ratings mean unknown (CORE-03).
 */
public record ConnectorCapability(
        String connectorStandard,
        ConnectorPowerType powerType,
        BigDecimal ratedCurrentAmps,
        BigDecimal ratedPowerKw,
        String supportedCommandsJson
) {
    public boolean isFullyUnknown() {
        return connectorStandard == null
                && powerType == null
                && ratedCurrentAmps == null
                && ratedPowerKw == null
                && (supportedCommandsJson == null || supportedCommandsJson.isBlank());
    }
}
