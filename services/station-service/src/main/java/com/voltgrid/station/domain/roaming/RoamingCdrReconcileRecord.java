package com.voltgrid.station.domain.roaming;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;

/** Sandbox roaming CDR reconcile draft against a versioned tariff snapshot. */
public record RoamingCdrReconcileRecord(
        String id,
        String organizationId,
        String partnerPartyId,
        String cdrId,
        String tariffVersionId,
        BigDecimal expectedAmountLkr,
        BigDecimal partnerAmountLkr,
        RoamingReconcileStatus status,
        boolean liveSettlementAuthorized,
        String note,
        int version,
        Instant createdAt,
        Instant updatedAt
) {
    public RoamingCdrReconcileRecord {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(organizationId, "organizationId");
        Objects.requireNonNull(partnerPartyId, "partnerPartyId");
        Objects.requireNonNull(cdrId, "cdrId");
        Objects.requireNonNull(tariffVersionId, "tariffVersionId");
        Objects.requireNonNull(expectedAmountLkr, "expectedAmountLkr");
        Objects.requireNonNull(partnerAmountLkr, "partnerAmountLkr");
        Objects.requireNonNull(status, "status");
        Objects.requireNonNull(note, "note");
        Objects.requireNonNull(createdAt, "createdAt");
        Objects.requireNonNull(updatedAt, "updatedAt");
        if (expectedAmountLkr.signum() < 0 || partnerAmountLkr.signum() < 0) {
            throw new IllegalArgumentException("amounts must be >= 0");
        }
        if (liveSettlementAuthorized) {
            throw new IllegalArgumentException("live roaming settlement must stay unauthorized");
        }
        if (note.isBlank()) {
            throw new IllegalArgumentException("note must not be blank");
        }
        if (version < 1) {
            throw new IllegalArgumentException("version must be >= 1");
        }
    }
}
