package com.voltgrid.station.domain.tariff;

import java.math.BigDecimal;
import java.util.Objects;

/**
 * Unit price in LKR (exact decimal). Optional taxBps is synthetic until counsel verifies rates.
 */
public record TariffComponent(
        TariffComponentType type,
        BigDecimal unitPriceLkr,
        Integer taxBps
) {
    public TariffComponent {
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(unitPriceLkr, "unitPriceLkr");
        if (unitPriceLkr.scale() > 6) {
            throw new IllegalArgumentException("unitPriceLkr scale must be <= 6");
        }
        if (unitPriceLkr.signum() < 0) {
            throw new IllegalArgumentException("unitPriceLkr must be non-negative");
        }
        if (taxBps != null && taxBps < 0) {
            throw new IllegalArgumentException("taxBps must be non-negative when present");
        }
    }
}
