package com.voltgrid.station.api.graphql;

public record ExportSettlementCsvInput(
        String organizationId,
        String snapshotId
) {
}
