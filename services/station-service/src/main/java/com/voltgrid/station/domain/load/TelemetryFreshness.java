package com.voltgrid.station.domain.load;

/** ENR-03 telemetry freshness for meter / PV / BESS inputs. */
public enum TelemetryFreshness {
    FRESH,
    STALE,
    MISSING
}
