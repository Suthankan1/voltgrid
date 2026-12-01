package com.voltgrid.station.domain.partner;

import java.time.Instant;
import java.util.Objects;
import java.util.Set;

/** Sandbox signed webhook subscription. Signing-secret fingerprint only. */
public record PartnerWebhookSubscription(
        String id,
        String organizationId,
        String clientId,
        String targetUrl,
        String signingSecretFingerprintSha256,
        Set<String> eventTypes,
        PartnerWebhookStatus status,
        boolean liveDeliveryAuthorized,
        String note,
        int version,
        Instant createdAt,
        Instant updatedAt
) {
    public PartnerWebhookSubscription {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(organizationId, "organizationId");
        Objects.requireNonNull(clientId, "clientId");
        Objects.requireNonNull(targetUrl, "targetUrl");
        Objects.requireNonNull(signingSecretFingerprintSha256, "signingSecretFingerprintSha256");
        Objects.requireNonNull(eventTypes, "eventTypes");
        Objects.requireNonNull(status, "status");
        Objects.requireNonNull(note, "note");
        Objects.requireNonNull(createdAt, "createdAt");
        Objects.requireNonNull(updatedAt, "updatedAt");
        eventTypes = Set.copyOf(eventTypes);
        if (targetUrl.isBlank() || note.isBlank()) {
            throw new IllegalArgumentException("targetUrl and note must not be blank");
        }
        if (!(targetUrl.startsWith("https://") || targetUrl.startsWith("http://localhost"))) {
            throw new IllegalArgumentException("targetUrl must be https or localhost http for sandbox");
        }
        if (!signingSecretFingerprintSha256.matches("[0-9a-f]{64}")) {
            throw new IllegalArgumentException("signingSecretFingerprintSha256 must be lowercase sha-256 hex");
        }
        if (eventTypes.isEmpty()) {
            throw new IllegalArgumentException("eventTypes must not be empty");
        }
        if (liveDeliveryAuthorized) {
            throw new IllegalArgumentException("live webhook delivery must stay unauthorized");
        }
        if (version < 1) {
            throw new IllegalArgumentException("version must be >= 1");
        }
    }
}
