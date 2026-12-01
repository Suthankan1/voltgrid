package com.voltgrid.station.application.wallet;

import com.voltgrid.station.domain.wallet.WalletAccount;
import com.voltgrid.station.domain.wallet.WalletAccountStatus;
import com.voltgrid.station.domain.wallet.WalletLiveMode;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * PAY-04 wallet/credits foundation.
 * {@link WalletLiveMode#DISABLED} — sandbox ledger holds only; no live top-up/capture/payout.
 */
@Service
public class WalletService {

    public static final WalletLiveMode LIVE_MODE = WalletLiveMode.DISABLED;

    private final WalletStore store;
    private final Clock clock;

    public WalletService(WalletStore store, Clock clock) {
        this.store = store;
        this.clock = clock;
    }

    public WalletLiveMode liveMode() {
        return LIVE_MODE;
    }

    public WalletAccount openSandboxAccount(String organizationId, String ownerSubjectId) {
        requireNonBlank(organizationId, "organizationId");
        requireNonBlank(ownerSubjectId, "ownerSubjectId");
        if (store.findByOwner(organizationId, ownerSubjectId).isPresent()) {
            throw new IllegalArgumentException("wallet already exists for owner");
        }
        Instant now = clock.instant();
        return store.save(new WalletAccount(
                newId(),
                organizationId.trim(),
                ownerSubjectId.trim(),
                BigDecimal.ZERO.setScale(2),
                BigDecimal.ZERO.setScale(2),
                WalletAccountStatus.ACTIVE_SANDBOX,
                false,
                "Sandbox wallet opened; live money movement DISABLED",
                1,
                now,
                now
        ));
    }

    public WalletAccount creditSandbox(
            String accountId,
            BigDecimal amountLkr,
            String idempotencyKey
    ) {
        requireNonBlank(idempotencyKey, "idempotencyKey");
        Objects.requireNonNull(amountLkr, "amountLkr");
        if (amountLkr.signum() <= 0) {
            throw new IllegalArgumentException("amountLkr must be positive");
        }
        WalletAccount current = store.findById(accountId)
                .orElseThrow(() -> new IllegalArgumentException("Wallet not found"));
        Instant now = clock.instant();
        BigDecimal next = current.availableBalanceLkr().add(amountLkr).setScale(2);
        return store.save(new WalletAccount(
                current.id(), current.organizationId(), current.ownerSubjectId(),
                next, current.heldBalanceLkr(), current.status(), false,
                "Sandbox credit applied (idempotency=" + idempotencyKey + "); live payout DISABLED",
                current.version() + 1, current.createdAt(), now
        ));
    }

    public WalletAccount holdForSession(String accountId, BigDecimal amountLkr) {
        Objects.requireNonNull(amountLkr, "amountLkr");
        if (amountLkr.signum() <= 0) {
            throw new IllegalArgumentException("amountLkr must be positive");
        }
        WalletAccount current = store.findById(accountId)
                .orElseThrow(() -> new IllegalArgumentException("Wallet not found"));
        if (current.availableBalanceLkr().compareTo(amountLkr) < 0) {
            throw new IllegalArgumentException("insufficient available balance for hold");
        }
        Instant now = clock.instant();
        return store.save(new WalletAccount(
                current.id(), current.organizationId(), current.ownerSubjectId(),
                current.availableBalanceLkr().subtract(amountLkr).setScale(2),
                current.heldBalanceLkr().add(amountLkr).setScale(2),
                current.status(), false,
                "Sandbox hold placed; live capture DISABLED",
                current.version() + 1, current.createdAt(), now
        ));
    }

    public void captureLive(String accountId, BigDecimal amountLkr) {
        if (LIVE_MODE == WalletLiveMode.DISABLED) {
            throw new IllegalStateException("Wallet live mode is DISABLED; sandbox ledger only");
        }
        throw new UnsupportedOperationException("live capture not implemented");
    }

    public boolean mayPayoutOrTopUpLive() {
        return false;
    }

    private static String newId() {
        return "wal_" + UUID.randomUUID().toString().replace("-", "");
    }

    private static void requireNonBlank(String value, String name) {
        Objects.requireNonNull(value, name);
        if (value.isBlank()) {
            throw new IllegalArgumentException(name + " must not be blank");
        }
    }
}
