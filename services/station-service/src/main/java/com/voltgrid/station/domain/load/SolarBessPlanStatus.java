package com.voltgrid.station.domain.load;

/** ENR-03 optimization plan lifecycle (shadow only). */
public enum SolarBessPlanStatus {
    DRAFT,
    SAFE_FALLBACK,
    OPTIMIZED_SHADOW,
    REJECTED,
    SUPERSEDED,
    CANCELED
}
