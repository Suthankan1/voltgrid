package com.voltgrid.station.domain.session;

/**
 * Truthful delivered-energy projection. UNKNOWN means no compatible samples;
 * UNCERTAIN means samples existed but could not form a trustworthy delta series.
 * Never invent a confirmed zero when status is not KNOWN.
 */
public enum DeliveredEnergyStatus {
    KNOWN,
    UNKNOWN,
    UNCERTAIN
}
