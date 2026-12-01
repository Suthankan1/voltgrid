package com.voltgrid.station.domain.tariff;

import java.math.BigDecimal;
import java.util.Objects;

/**
 * Normalized session quantities for quote/bill. Energy must be delivered kWh, not raw register.
 */
public record SessionUsage(
        BigDecimal energyKwh,
        BigDecimal durationMinutes,
        BigDecimal idleMinutes,
        BigDecimal sessionCount,
        MeterQuality meterQuality
) {
    public SessionUsage {
        Objects.requireNonNull(meterQuality, "meterQuality");
        if (sessionCount == null) {
            sessionCount = BigDecimal.ONE;
        }
        if (durationMinutes == null) {
            durationMinutes = BigDecimal.ZERO;
        }
        if (idleMinutes == null) {
            idleMinutes = BigDecimal.ZERO;
        }
        if (durationMinutes.signum() < 0 || idleMinutes.signum() < 0 || sessionCount.signum() < 0) {
            throw new IllegalArgumentException("duration, idle and sessionCount must be non-negative");
        }
    }

    public static SessionUsage estimate(
            BigDecimal energyKwh,
            BigDecimal durationMinutes,
            BigDecimal idleMinutes
    ) {
        return new SessionUsage(energyKwh, durationMinutes, idleMinutes, BigDecimal.ONE, MeterQuality.VALID);
    }
}
