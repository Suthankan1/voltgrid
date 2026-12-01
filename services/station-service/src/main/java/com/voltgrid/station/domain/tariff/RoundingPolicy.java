package com.voltgrid.station.domain.tariff;

import java.math.RoundingMode;

/**
 * Explicit LKR money rounding. Scale 2 (cents); no binary floating point.
 * Tax/pricing rates remain counsel-gated; this only defines arithmetic.
 */
public enum RoundingPolicy {
    HALF_UP_SCALE_2(2, RoundingMode.HALF_UP);

    private final int scale;
    private final RoundingMode mode;

    RoundingPolicy(int scale, RoundingMode mode) {
        this.scale = scale;
        this.mode = mode;
    }

    public int scale() {
        return scale;
    }

    public RoundingMode mode() {
        return mode;
    }
}
