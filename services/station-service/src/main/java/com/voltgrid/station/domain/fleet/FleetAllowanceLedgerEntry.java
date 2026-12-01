package com.voltgrid.station.domain.fleet;

import java.time.Instant;
import java.util.Objects;

public record FleetAllowanceLedgerEntry(
        String id,
        String organizationId,
        String fleetId,
        String ruleId,
        AllowanceLedgerOperation operation,
        long amountMinor,
        String operationRef,
        String sessionRef,
        String actorId,
        Instant createdAt
) {
    public FleetAllowanceLedgerEntry {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(organizationId, "organizationId");
        Objects.requireNonNull(fleetId, "fleetId");
        Objects.requireNonNull(ruleId, "ruleId");
        Objects.requireNonNull(operation, "operation");
        Objects.requireNonNull(operationRef, "operationRef");
        Objects.requireNonNull(actorId, "actorId");
        Objects.requireNonNull(createdAt, "createdAt");
        if (amountMinor <= 0) {
            throw new IllegalArgumentException("amountMinor must be > 0");
        }
    }
}
