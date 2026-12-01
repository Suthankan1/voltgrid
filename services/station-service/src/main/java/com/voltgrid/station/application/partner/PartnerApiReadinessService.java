package com.voltgrid.station.application.partner;

import com.voltgrid.station.domain.partner.PartnerApiActivationMode;
import com.voltgrid.station.domain.partner.PartnerApiClient;
import com.voltgrid.station.domain.partner.PartnerClientStatus;
import com.voltgrid.station.domain.partner.PartnerWebhookStatus;
import com.voltgrid.station.domain.partner.PartnerWebhookSubscription;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Clock;
import java.time.Instant;
import java.util.HexFormat;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * INT-03 partner API / webhook readiness foundation.
 * {@link PartnerApiActivationMode#DISABLED} — sandbox client/webhook registration only; no live traffic.
 */
@Service
public class PartnerApiReadinessService {

    public static final PartnerApiActivationMode ACTIVATION_MODE = PartnerApiActivationMode.DISABLED;
    public static final Set<String> ALLOWED_SCOPES = Set.of(
            "locations:read",
            "sessions:read",
            "tariffs:read",
            "webhooks:manage"
    );
    public static final Set<String> ALLOWED_EVENTS = Set.of(
            "session.started",
            "session.ended",
            "location.status_changed"
    );
    public static final int MAX_QUOTA_PER_MINUTE = 120;

    private final PartnerApiStore store;
    private final Clock clock;

    public PartnerApiReadinessService(PartnerApiStore store, Clock clock) {
        this.store = store;
        this.clock = clock;
    }

    public PartnerApiActivationMode activationMode() {
        return ACTIVATION_MODE;
    }

    public PartnerApiClient registerSandboxClient(
            String organizationId,
            String clientKeyId,
            String rawApiKeyMaterial,
            Set<String> scopes,
            int quotaPerMinute,
            String idempotencyKey
    ) {
        requireNonBlank(organizationId, "organizationId");
        requireNonBlank(clientKeyId, "clientKeyId");
        requireNonBlank(rawApiKeyMaterial, "rawApiKeyMaterial");
        requireNonBlank(idempotencyKey, "idempotencyKey");
        Objects.requireNonNull(scopes, "scopes");
        if (quotaPerMinute <= 0 || quotaPerMinute > MAX_QUOTA_PER_MINUTE) {
            throw new IllegalArgumentException("quotaPerMinute must be 1.." + MAX_QUOTA_PER_MINUTE);
        }
        if (scopes.isEmpty() || !ALLOWED_SCOPES.containsAll(scopes)) {
            throw new IllegalArgumentException("scopes must be a non-empty subset of allowed sandbox scopes");
        }
        if (!store.claimIdempotencyKey(organizationId, idempotencyKey)) {
            throw new IllegalArgumentException("idempotencyKey already used");
        }

        String fingerprint = sha256Hex(rawApiKeyMaterial);
        if (store.findByKeyFingerprint(fingerprint).isPresent()) {
            throw new IllegalArgumentException("API key fingerprint already registered");
        }

        Instant now = clock.instant();
        return store.saveClient(new PartnerApiClient(
                newClientId(),
                organizationId.trim(),
                clientKeyId.trim(),
                fingerprint,
                scopes,
                quotaPerMinute,
                PartnerClientStatus.SANDBOX_READY,
                false,
                "Sandbox partner client registered; live traffic DISABLED",
                1,
                now,
                now
        ));
    }

    public PartnerWebhookSubscription registerSandboxWebhook(
            String organizationId,
            String clientId,
            String targetUrl,
            String rawSigningSecret,
            Set<String> eventTypes,
            String idempotencyKey
    ) {
        requireNonBlank(organizationId, "organizationId");
        requireNonBlank(clientId, "clientId");
        requireNonBlank(targetUrl, "targetUrl");
        requireNonBlank(rawSigningSecret, "rawSigningSecret");
        requireNonBlank(idempotencyKey, "idempotencyKey");
        Objects.requireNonNull(eventTypes, "eventTypes");

        PartnerApiClient client = store.findClient(clientId)
                .orElseThrow(() -> new IllegalArgumentException("Partner client not found"));
        if (!client.organizationId().equals(organizationId.trim())) {
            throw new IllegalArgumentException("Partner client does not belong to organization");
        }
        if (client.status() == PartnerClientStatus.REVOKED) {
            throw new IllegalArgumentException("Partner client is revoked");
        }
        if (eventTypes.isEmpty() || !ALLOWED_EVENTS.containsAll(eventTypes)) {
            throw new IllegalArgumentException("eventTypes must be a non-empty subset of allowed sandbox events");
        }
        if (!store.claimIdempotencyKey(organizationId, idempotencyKey)) {
            throw new IllegalArgumentException("idempotencyKey already used");
        }

        Instant now = clock.instant();
        return store.saveWebhook(new PartnerWebhookSubscription(
                newWebhookId(),
                organizationId.trim(),
                clientId,
                targetUrl.trim(),
                sha256Hex(rawSigningSecret),
                eventTypes,
                PartnerWebhookStatus.SANDBOX_READY,
                false,
                "Sandbox webhook registered; live delivery DISABLED",
                1,
                now,
                now
        ));
    }

    public void deliverLiveWebhook(String subscriptionId, String payload) {
        if (ACTIVATION_MODE == PartnerApiActivationMode.DISABLED) {
            throw new IllegalStateException(
                    "Partner API/webhook activation is DISABLED; sandbox registration only"
            );
        }
        throw new UnsupportedOperationException("live delivery not implemented");
    }

    public boolean mayAuthorizeLivePartnerTraffic() {
        return false;
    }

    public boolean withinQuota(int requestsInWindow, int quotaPerMinute) {
        return requestsInWindow >= 0 && requestsInWindow <= quotaPerMinute;
    }

    static String sha256Hex(String material) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(material.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().withLowerCase().formatHex(hash);
        } catch (NoSuchAlgorithmException error) {
            throw new IllegalStateException("SHA-256 unavailable", error);
        }
    }

    private static String newClientId() {
        return "pac_" + UUID.randomUUID().toString().replace("-", "");
    }

    private static String newWebhookId() {
        return "pwh_" + UUID.randomUUID().toString().replace("-", "");
    }

    private static void requireNonBlank(String value, String name) {
        Objects.requireNonNull(value, name);
        if (value.isBlank()) {
            throw new IllegalArgumentException(name + " must not be blank");
        }
    }
}
