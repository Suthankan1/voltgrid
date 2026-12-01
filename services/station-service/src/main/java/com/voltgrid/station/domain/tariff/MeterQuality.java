package com.voltgrid.station.domain.tariff;

/**
 * Normalized meter provenance for billing. Uncertain quality must not invent energy cost.
 */
public enum MeterQuality {
    VALID,
    MISSING,
    NEGATIVE,
    RESET,
    INCOMPLETE
}
