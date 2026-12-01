package com.voltgrid.station.domain.host;

import java.time.Instant;
import java.util.Objects;

/**
 * Read-only host pilot snapshot. Missing/stale observations stay explicit — never invent uptime.
 */
public record HostSiteOperationalSnapshot(
        String organizationId,
        String siteId,
        String siteName,
        int stationCount,
        int onlineStationCount,
        ObservationFreshness freshness,
        Instant observedAt,
        String note
) {
    public enum ObservationFreshness {
        FRESH,
        STALE,
        MISSING
    }

    public HostSiteOperationalSnapshot {
        Objects.requireNonNull(organizationId, "organizationId");
        Objects.requireNonNull(siteId, "siteId");
        Objects.requireNonNull(siteName, "siteName");
        Objects.requireNonNull(freshness, "freshness");
        if (stationCount < 0 || onlineStationCount < 0 || onlineStationCount > stationCount) {
            throw new IllegalArgumentException("invalid station counts");
        }
    }
}
