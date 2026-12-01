package com.voltgrid.station.api.graphql;

public record OfflineDisconnectDispositionInput(
        String organizationId,
        String commandStatus,
        String transactionId
) {
}
