package com.voltgrid.station.api.graphql;

import java.util.List;

public record DriverChargingHistoryPageView(
        List<DriverChargingHistoryItemView> content,
        int page,
        int size,
        long totalElements,
        int totalPages,
        boolean hasNext,
        String exportMode
) {
}
