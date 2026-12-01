package com.voltgrid.station.api.graphql;

import com.voltgrid.station.domain.fleet.AllowanceLedgerOperation;
import com.voltgrid.station.domain.fleet.FleetAllowanceLedgerEntry;

public record FleetAllowanceLedgerEntryView(
        String id,
        String organizationId,
        String fleetId,
        String ruleId,
        AllowanceLedgerOperation operation,
        int amountMinor,
        String operationRef,
        String sessionRef,
        String actorId,
        String createdAt
) {
    public static FleetAllowanceLedgerEntryView from(FleetAllowanceLedgerEntry entry) {
        return new FleetAllowanceLedgerEntryView(
                entry.id(),
                entry.organizationId(),
                entry.fleetId(),
                entry.ruleId(),
                entry.operation(),
                Math.toIntExact(entry.amountMinor()),
                entry.operationRef(),
                entry.sessionRef(),
                entry.actorId(),
                entry.createdAt().toString()
        );
    }
}
