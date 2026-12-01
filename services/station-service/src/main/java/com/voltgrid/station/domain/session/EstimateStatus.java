package com.voltgrid.station.domain.session;

/**
 * Cost estimate for live session. Estimates are not payments and must not imply settlement.
 */
public enum EstimateStatus {
    AVAILABLE,
    UNAVAILABLE,
    DISABLED
}
