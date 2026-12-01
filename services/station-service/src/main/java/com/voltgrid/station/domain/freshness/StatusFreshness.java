package com.voltgrid.station.domain.freshness;

/**
 * Trust classification for observed station/connector state (CORE-04).
 * STALE and UNKNOWN must never be treated as definitive availability.
 */
public enum StatusFreshness {
    FRESH,
    STALE,
    UNKNOWN
}
