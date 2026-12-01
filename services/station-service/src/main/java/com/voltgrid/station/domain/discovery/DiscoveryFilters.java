package com.voltgrid.station.domain.discovery;

import java.math.BigDecimal;

/**
 * Optional discovery filters. Null means unrestricted for that dimension.
 */
public record DiscoveryFilters(
        String powerType,
        String connectorStandard,
        String accessibilityStatus,
        boolean requireDefinitiveAvailability,
        BigDecimal minRatedPowerKw
) {
    public DiscoveryFilters {
        if (powerType != null && powerType.isBlank()) {
            throw new IllegalArgumentException("powerType must not be blank when provided");
        }
        if (connectorStandard != null && connectorStandard.isBlank()) {
            throw new IllegalArgumentException("connectorStandard must not be blank when provided");
        }
        if (accessibilityStatus != null && accessibilityStatus.isBlank()) {
            throw new IllegalArgumentException("accessibilityStatus must not be blank when provided");
        }
        if (minRatedPowerKw != null && minRatedPowerKw.signum() <= 0) {
            throw new IllegalArgumentException("minRatedPowerKw must be positive when provided");
        }
    }

    public static DiscoveryFilters none() {
        return new DiscoveryFilters(null, null, null, false, null);
    }
}
