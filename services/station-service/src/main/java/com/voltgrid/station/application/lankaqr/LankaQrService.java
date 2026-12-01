package com.voltgrid.station.application.lankaqr;

import com.voltgrid.station.domain.lankaqr.LankaQrCaptureMode;
import com.voltgrid.station.domain.lankaqr.LankaQrIntentStatus;
import com.voltgrid.station.domain.lankaqr.LankaQrPaymentIntent;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * PAY-03 LANKAQR / ad-hoc QR foundation.
 * {@link LankaQrCaptureMode#DISABLED} — sandbox intents only; no live acquirer capture.
 */
@Service
public class LankaQrService {

    public static final LankaQrCaptureMode CAPTURE_MODE = LankaQrCaptureMode.DISABLED;
    public static final Duration DEFAULT_TTL = Duration.ofMinutes(15);

    private final LankaQrStore store;
    private final Clock clock;

    public LankaQrService(LankaQrStore store, Clock clock) {
        this.store = store;
        this.clock = clock;
    }

    public LankaQrCaptureMode captureMode() {
        return CAPTURE_MODE;
    }

    public LankaQrPaymentIntent createSandboxIntent(
            String organizationId,
            String orderReference,
            String sessionOrOrderId,
            BigDecimal amountLkr,
            Duration ttl
    ) {
        requireNonBlank(organizationId, "organizationId");
        requireNonBlank(orderReference, "orderReference");
        requireNonBlank(sessionOrOrderId, "sessionOrOrderId");
        Objects.requireNonNull(amountLkr, "amountLkr");
        if (amountLkr.signum() <= 0) {
            throw new IllegalArgumentException("amountLkr must be positive");
        }
        if (store.findByOrderReference(organizationId, orderReference).isPresent()) {
            throw new IllegalArgumentException("orderReference already used");
        }
        Duration effectiveTtl = ttl == null ? DEFAULT_TTL : ttl;
        if (effectiveTtl.isNegative() || effectiveTtl.isZero() || effectiveTtl.compareTo(Duration.ofHours(2)) > 0) {
            throw new IllegalArgumentException("ttl must be within (0, 2h]");
        }

        Instant now = clock.instant();
        return store.save(new LankaQrPaymentIntent(
                newId(),
                organizationId.trim(),
                orderReference.trim(),
                sessionOrOrderId.trim(),
                amountLkr.setScale(2),
                now.plus(effectiveTtl),
                LankaQrIntentStatus.CREATED_SANDBOX,
                false,
                "Sandbox QR intent; live LANKAQR capture DISABLED pending bank/acquirer approval",
                1,
                now,
                now
        ));
    }

    public LankaQrPaymentIntent expireIfNeeded(String intentId) {
        LankaQrPaymentIntent current = store.findById(intentId)
                .orElseThrow(() -> new IllegalArgumentException("Intent not found"));
        Instant now = clock.instant();
        if (!now.isBefore(current.expiresAt()) && current.status() == LankaQrIntentStatus.CREATED_SANDBOX) {
            return store.save(new LankaQrPaymentIntent(
                    current.id(), current.organizationId(), current.orderReference(), current.sessionOrOrderId(),
                    current.amountLkr(), current.expiresAt(), LankaQrIntentStatus.EXPIRED, false,
                    current.disclosureNote() + " [expired]", current.version() + 1, current.createdAt(), now
            ));
        }
        return current;
    }

    public void captureLive(String intentId) {
        if (CAPTURE_MODE == LankaQrCaptureMode.DISABLED) {
            throw new IllegalStateException(
                    "LANKAQR capture is DISABLED; sandbox intents only; no live acquirer calls"
            );
        }
        throw new UnsupportedOperationException("live capture not implemented");
    }

    public boolean mayCallLiveAcquirer() {
        return false;
    }

    private static String newId() {
        return "lqr_" + UUID.randomUUID().toString().replace("-", "");
    }

    private static void requireNonBlank(String value, String name) {
        Objects.requireNonNull(value, name);
        if (value.isBlank()) {
            throw new IllegalArgumentException(name + " must not be blank");
        }
    }
}
