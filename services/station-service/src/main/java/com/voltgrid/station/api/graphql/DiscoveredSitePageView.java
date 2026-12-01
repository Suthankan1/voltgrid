package com.voltgrid.station.api.graphql;

import java.util.List;

public record DiscoveredSitePageView(
        List<DiscoveredSiteView> content,
        int page,
        int size,
        long totalElements,
        int totalPages,
        boolean hasNext,
        String mapProviderMode
) {
}
