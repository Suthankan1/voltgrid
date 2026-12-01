package com.voltgrid.station.domain.ocpi;

import java.time.Instant;
import java.util.Objects;
import java.util.Set;

/**
 * Sandbox OCPI credentials / version negotiation record.
 * Token fingerprints only; live module sync unauthorized.
 */
public record OcpiCredentialHandshake(
        String id,
        String organizationId,
        OcpiRole role,
        String partnerPartyId,
        String targetVersion,
        boolean compat221Requested,
        String tokenAFingerprintSha256,
        String tokenCFingerprintSha256,
        Set<String> modulesAdvertised,
        Set<String> modulesLiveEnabled,
        OcpiCredentialStatus status,
        boolean liveSyncAuthorized,
        String note,
        int version,
        Instant createdAt,
        Instant updatedAt
) {
    public OcpiCredentialHandshake {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(organizationId, "organizationId");
        Objects.requireNonNull(role, "role");
        Objects.requireNonNull(partnerPartyId, "partnerPartyId");
        Objects.requireNonNull(targetVersion, "targetVersion");
        Objects.requireNonNull(tokenAFingerprintSha256, "tokenAFingerprintSha256");
        Objects.requireNonNull(modulesAdvertised, "modulesAdvertised");
        Objects.requireNonNull(modulesLiveEnabled, "modulesLiveEnabled");
        Objects.requireNonNull(status, "status");
        Objects.requireNonNull(note, "note");
        Objects.requireNonNull(createdAt, "createdAt");
        Objects.requireNonNull(updatedAt, "updatedAt");
        modulesAdvertised = Set.copyOf(modulesAdvertised);
        modulesLiveEnabled = Set.copyOf(modulesLiveEnabled);
        if (organizationId.isBlank() || partnerPartyId.isBlank() || note.isBlank()) {
            throw new IllegalArgumentException("organizationId, partnerPartyId and note must not be blank");
        }
        if (!tokenAFingerprintSha256.matches("[0-9a-f]{64}")) {
            throw new IllegalArgumentException("tokenAFingerprintSha256 must be lowercase sha-256 hex");
        }
        if (tokenCFingerprintSha256 != null && !tokenCFingerprintSha256.matches("[0-9a-f]{64}")) {
            throw new IllegalArgumentException("tokenCFingerprintSha256 must be lowercase sha-256 hex");
        }
        if (liveSyncAuthorized) {
            throw new IllegalArgumentException("live OCPI sync must stay unauthorized");
        }
        if (!modulesLiveEnabled.isEmpty()) {
            throw new IllegalArgumentException("live OCPI modules must stay empty while DISABLED");
        }
        if (version < 1) {
            throw new IllegalArgumentException("version must be >= 1");
        }
    }
}
