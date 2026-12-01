package com.voltgrid.station.domain.wallet;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;

/** Sandbox wallet account. Balance tracked in LKR; live money movement unauthorized. */
public record WalletAccount(
        String id,
        String organizationId,
        String ownerSubjectId,
        BigDecimal availableBalanceLkr,
        BigDecimal heldBalanceLkr,
        WalletAccountStatus status,
        boolean liveMoneyMovementAuthorized,
        String note,
        int version,
        Instant createdAt,
        Instant updatedAt
) {
    public WalletAccount {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(organizationId, "organizationId");
        Objects.requireNonNull(ownerSubjectId, "ownerSubjectId");
        Objects.requireNonNull(availableBalanceLkr, "availableBalanceLkr");
        Objects.requireNonNull(heldBalanceLkr, "heldBalanceLkr");
        Objects.requireNonNull(status, "status");
        Objects.requireNonNull(note, "note");
        Objects.requireNonNull(createdAt, "createdAt");
        Objects.requireNonNull(updatedAt, "updatedAt");
        if (availableBalanceLkr.scale() > 2 || heldBalanceLkr.scale() > 2) {
            throw new IllegalArgumentException("LKR amounts must have scale <= 2");
        }
        if (availableBalanceLkr.signum() < 0 || heldBalanceLkr.signum() < 0) {
            throw new IllegalArgumentException("balances must be >= 0");
        }
        if (liveMoneyMovementAuthorized) {
            throw new IllegalArgumentException("live money movement must stay unauthorized");
        }
        if (version < 1) {
            throw new IllegalArgumentException("version must be >= 1");
        }
        if (note.isBlank()) {
            throw new IllegalArgumentException("note must not be blank");
        }
    }
}
