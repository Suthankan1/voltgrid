package com.voltgrid.station.application.gateway;

import com.voltgrid.station.domain.gateway.GatewayIntentStatus;
import com.voltgrid.station.domain.gateway.GatewayLiveMode;
import com.voltgrid.station.domain.gateway.GatewayPaymentOption;
import com.voltgrid.station.domain.gateway.LicensedGatewayPaymentIntent;
import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.EnumSet;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * PAY-02 licensed gateway foundation.
 * {@link GatewayLiveMode#DISABLED} — synthetic sandbox adapters only; no live provider/PCI capture.
 * Never accepts or stores PAN/CVV.
 */
@Service
public class LicensedGatewayService {

    public static final GatewayLiveMode LIVE_MODE = GatewayLiveMode.DISABLED;
    public static final Duration DEFAULT_TTL = Duration.ofMinutes(30);
    public static final Set<GatewayPaymentOption> COMPLIANT_OPTIONS = EnumSet.allOf(GatewayPaymentOption.class);

    /** Synthetic HMAC secret for sandbox callback verification only — not a production credential. */
    static final String SANDBOX_CALLBACK_SECRET = "voltgrid-pay02-sandbox-hmac-not-for-production";

    private final LicensedGatewayStore store;
    private final Clock clock;

    public LicensedGatewayService(LicensedGatewayStore store, Clock clock) {
        this.store = store;
        this.clock = clock;
    }

    public GatewayLiveMode liveMode() {
        return LIVE_MODE;
    }

    public Set<GatewayPaymentOption> compliantPaymentOptions() {
        return COMPLIANT_OPTIONS;
    }

    public boolean mayCallLiveProvider() {
        return false;
    }

    public LicensedGatewayPaymentIntent createSandboxIntent(
            String organizationId,
            String idempotencyKey,
            String sessionOrOrderId,
            GatewayPaymentOption paymentOption,
            BigDecimal amountLkr,
            Duration ttl
    ) {
        requireNonBlank(organizationId, "organizationId");
        requireNonBlank(idempotencyKey, "idempotencyKey");
        requireNonBlank(sessionOrOrderId, "sessionOrOrderId");
        Objects.requireNonNull(paymentOption, "paymentOption");
        Objects.requireNonNull(amountLkr, "amountLkr");
        if (!COMPLIANT_OPTIONS.contains(paymentOption)) {
            throw new IllegalArgumentException("paymentOption not supported");
        }
        if (amountLkr.signum() <= 0) {
            throw new IllegalArgumentException("amountLkr must be positive");
        }

        var existing = store.findByIdempotencyKey(organizationId, idempotencyKey);
        if (existing.isPresent()) {
            LicensedGatewayPaymentIntent prior = existing.get();
            if (prior.paymentOption() != paymentOption
                    || prior.amountLkr().compareTo(amountLkr.setScale(2)) != 0
                    || !prior.sessionOrOrderId().equals(sessionOrOrderId.trim())) {
                throw new IllegalArgumentException("idempotencyKey reuse with mismatched payload");
            }
            return prior;
        }

        Duration effectiveTtl = ttl == null ? DEFAULT_TTL : ttl;
        if (effectiveTtl.isNegative() || effectiveTtl.isZero() || effectiveTtl.compareTo(Duration.ofHours(2)) > 0) {
            throw new IllegalArgumentException("ttl must be within (0, 2h]");
        }

        Instant now = clock.instant();
        String nonce = "nonce_" + UUID.randomUUID().toString().replace("-", "");
        return store.save(new LicensedGatewayPaymentIntent(
                newId(),
                organizationId.trim(),
                idempotencyKey.trim(),
                sessionOrOrderId.trim(),
                paymentOption,
                amountLkr.setScale(2),
                "LKR",
                now.plus(effectiveTtl),
                GatewayIntentStatus.CREATED_SANDBOX,
                "sandbox_" + paymentOption.name().toLowerCase(Locale.ROOT),
                nonce,
                false,
                "Sandbox gateway intent (" + paymentOption + "); live provider capture DISABLED; no PAN/CVV stored",
                1,
                now,
                now
        ));
    }

    public LicensedGatewayPaymentIntent markPending(String intentId) {
        LicensedGatewayPaymentIntent current = requireIntent(intentId);
        if (current.status() != GatewayIntentStatus.CREATED_SANDBOX) {
            throw new IllegalStateException("only CREATED_SANDBOX intents may become pending");
        }
        Instant now = clock.instant();
        return store.save(copy(current, GatewayIntentStatus.PENDING_SANDBOX, current.disclosureNote(), now));
    }

    public LicensedGatewayPaymentIntent applySignedSandboxCallback(
            String intentId,
            String outcome,
            BigDecimal reportedAmountLkr,
            String reportedCurrency,
            String signatureHex
    ) {
        LicensedGatewayPaymentIntent current = requireIntent(intentId);
        Instant now = clock.instant();
        if (!now.isBefore(current.expiresAt())) {
            return store.save(copy(current, GatewayIntentStatus.EXPIRED, current.disclosureNote() + " [expired before callback]", now));
        }
        if (current.status() == GatewayIntentStatus.SUCCEEDED_SANDBOX
                || current.status() == GatewayIntentStatus.DECLINED_SANDBOX
                || current.status() == GatewayIntentStatus.CANCELED_SANDBOX) {
            return current;
        }

        String expected = signCallback(current.id(), current.callbackNonce(), outcome, reportedAmountLkr, reportedCurrency);
        if (signatureHex == null || !constantTimeEquals(expected, signatureHex.trim().toLowerCase(Locale.ROOT))) {
            throw new IllegalArgumentException("invalid or forged callback signature");
        }
        if (reportedAmountLkr == null || reportedAmountLkr.compareTo(current.amountLkr()) != 0
                || reportedCurrency == null || !"LKR".equals(reportedCurrency)) {
            return store.save(copy(
                    current,
                    GatewayIntentStatus.UNCERTAIN_SANDBOX,
                    current.disclosureNote() + " [amount/currency mismatch]",
                    now
            ));
        }

        GatewayIntentStatus next = switch (outcome == null ? "" : outcome.trim().toUpperCase(Locale.ROOT)) {
            case "SUCCESS" -> GatewayIntentStatus.SUCCEEDED_SANDBOX;
            case "DECLINE" -> GatewayIntentStatus.DECLINED_SANDBOX;
            case "CANCEL" -> GatewayIntentStatus.CANCELED_SANDBOX;
            case "TIMEOUT" -> GatewayIntentStatus.UNCERTAIN_SANDBOX;
            default -> throw new IllegalArgumentException("unknown sandbox outcome");
        };
        return store.save(copy(current, next, current.disclosureNote() + " [callback=" + outcome + "]", now));
    }

    public LicensedGatewayPaymentIntent expireIfNeeded(String intentId) {
        LicensedGatewayPaymentIntent current = requireIntent(intentId);
        Instant now = clock.instant();
        if (!now.isBefore(current.expiresAt())
                && (current.status() == GatewayIntentStatus.CREATED_SANDBOX
                || current.status() == GatewayIntentStatus.PENDING_SANDBOX)) {
            return store.save(copy(current, GatewayIntentStatus.EXPIRED, current.disclosureNote() + " [expired]", now));
        }
        return current;
    }

    public void captureLive(String intentId) {
        if (LIVE_MODE == GatewayLiveMode.DISABLED) {
            throw new IllegalStateException(
                    "Licensed gateway capture is DISABLED; sandbox intents only; no live provider calls"
            );
        }
        throw new UnsupportedOperationException("live capture not implemented");
    }

    /** Builds a sandbox callback signature for contract tests. */
    public String signSandboxCallback(
            String intentId,
            String outcome,
            BigDecimal amountLkr,
            String currency
    ) {
        LicensedGatewayPaymentIntent current = requireIntent(intentId);
        return signCallback(current.id(), current.callbackNonce(), outcome, amountLkr, currency);
    }

    private LicensedGatewayPaymentIntent requireIntent(String intentId) {
        requireNonBlank(intentId, "intentId");
        return store.findById(intentId).orElseThrow(() -> new IllegalArgumentException("Intent not found"));
    }

    private static LicensedGatewayPaymentIntent copy(
            LicensedGatewayPaymentIntent current,
            GatewayIntentStatus status,
            String note,
            Instant updatedAt
    ) {
        return new LicensedGatewayPaymentIntent(
                current.id(), current.organizationId(), current.idempotencyKey(), current.sessionOrOrderId(),
                current.paymentOption(), current.amountLkr(), current.currencyCode(), current.expiresAt(),
                status, current.providerReference(), current.callbackNonce(), false, note,
                current.version() + 1, current.createdAt(), updatedAt
        );
    }

    private static String signCallback(
            String intentId,
            String nonce,
            String outcome,
            BigDecimal amountLkr,
            String currency
    ) {
        String payload = intentId + "|" + nonce + "|" + (outcome == null ? "" : outcome.trim().toUpperCase(Locale.ROOT))
                + "|" + (amountLkr == null ? "" : amountLkr.setScale(2).toPlainString())
                + "|" + (currency == null ? "" : currency);
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(SANDBOX_CALLBACK_SECRET.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            return HexFormat.of().formatHex(mac.doFinal(payload.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception error) {
            throw new IllegalStateException("unable to sign sandbox callback", error);
        }
    }

    private static boolean constantTimeEquals(String a, String b) {
        if (a == null || b == null || a.length() != b.length()) {
            return false;
        }
        int diff = 0;
        for (int i = 0; i < a.length(); i++) {
            diff |= a.charAt(i) ^ b.charAt(i);
        }
        return diff == 0;
    }

    private static String newId() {
        return "lgw_" + UUID.randomUUID().toString().replace("-", "");
    }

    private static void requireNonBlank(String value, String name) {
        Objects.requireNonNull(value, name);
        if (value.isBlank()) {
            throw new IllegalArgumentException(name + " must not be blank");
        }
    }
}
