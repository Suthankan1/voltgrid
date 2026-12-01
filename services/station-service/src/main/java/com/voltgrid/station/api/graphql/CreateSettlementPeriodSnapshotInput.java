package com.voltgrid.station.api.graphql;

import java.util.List;

public record CreateSettlementPeriodSnapshotInput(
        String organizationId,
        String scopeType,
        String scopeId,
        String periodStart,
        String periodEnd,
        List<SettlementLedgerSourceLineInput> sourceLines
) {
}
