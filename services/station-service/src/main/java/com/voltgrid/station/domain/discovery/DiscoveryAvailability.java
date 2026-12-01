package com.voltgrid.station.domain.discovery;

/**
 * Driver-facing availability summary. STALE/UNKNOWN are never treated as definitive free capacity.
 */
public enum DiscoveryAvailability {
    DEFINITIVELY_AVAILABLE,
    OCCUPIED_OR_UNAVAILABLE,
    STALE,
    UNKNOWN
}
