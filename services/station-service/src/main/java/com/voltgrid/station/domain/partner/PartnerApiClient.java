package com.voltgrid.station.domain.partner;

import java.time.Instant;
import java.util.Objects;
import java.util.Set;

/** Sandbox partner API client. Stores key fingerprints only — never raw secrets. */
public record PartnerApiClient(
        String id,
        String organizationId,
        String clientKeyId,
        String keyFingerprintSha256,
        Set<String> scopes,
        int quotaPerMinute,
        PartnerClientStatus status,
        boolean liveTrafficAuthorized,
        String note,
        int version,
        Instant createdAt,
        Instant updatedAt
) {
    public PartnerApiClient {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(organizationId, "organizationId");
        Objects.requireNonNull(clientKeyId, "clientKeyId");
        Objects.requireNonNull(keyFingerprintSha256, "keyFingerprintSha256");
        Objects.requireNonNull(scopes, "scopes");
        Objects.requireNonNull(status, "status");
        Objects.requireNonNull(note, "note");
        Objects.requireNonNull(createdAt, "createdAt");
        Objects.requireNonNull(updatedAt, "updatedAt");
        scopes = Set.copyOf(scopes);
        if (organizationId.isBlank() || clientKeyId.isBlank() || note.isBlank()) {
            throw new IllegalArgumentException("organizationId, clientKeyId and note must not be blank");
        }
        if (!keyFingerprintSha256.matches("[0-9a-f]{64}")) {
            throw new IllegalArgumentException("keyFingerprintSha256 must be lowercase sha-256 hex");
        }
        if (quotaPerMinute <= 0) {
            throw new IllegalArgumentException("quotaPerMinute must be > 0");
        }
        if (liveTrafficAuthorized) {
            throw new IllegalArgumentException("live partner traffic must stay unauthorized");
        }
        if (version < 1) {
            throw new IllegalArgumentException("version must be >= 1");
        }
    }
}
