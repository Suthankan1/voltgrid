package com.voltgrid.station.api.graphql;

public record SettlementLedgerSourceLineInput(
        String referenceId,
        Integer grossMinor,
        Integer refundMinor,
        Integer feeMinor
) {
}
