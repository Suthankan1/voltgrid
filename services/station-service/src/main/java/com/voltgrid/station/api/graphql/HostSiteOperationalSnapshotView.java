package com.voltgrid.station.api.graphql;

import com.voltgrid.station.domain.host.HostSiteOperationalSnapshot;

/**
 * HOST-01 GraphQL view. {@code uptimeClaimAllowed} stays false — never invent uptime %.
 */
public record HostSiteOperationalSnapshotView(
        String organizationId,
        String siteId,
        String siteName,
        int stationCount,
        int onlineStationCount,
        String freshness,
        String observedAt,
        String note,
        boolean uptimeClaimAllowed
) {
    public static HostSiteOperationalSnapshotView from(HostSiteOperationalSnapshot snapshot) {
        return new HostSiteOperationalSnapshotView(
                snapshot.organizationId(),
                snapshot.siteId(),
                snapshot.siteName(),
                snapshot.stationCount(),
                snapshot.onlineStationCount(),
                snapshot.freshness().name(),
                snapshot.observedAt() != null ? snapshot.observedAt().toString() : null,
                snapshot.note(),
                false
        );
    }
}
