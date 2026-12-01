package com.voltgrid.station.api.graphql;

public record CloseSettlementPeriodSnapshotInput(
        String organizationId,
        String snapshotId
) {
}
