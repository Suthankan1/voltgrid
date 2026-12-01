package com.voltgrid.authorization.domain.pnc;

import java.time.Instant;
import java.util.Objects;

/**
 * Sandbox contract/device certificate metadata for INT-04.
 * Stores fingerprints and subject identity only — never raw PEMs.
 */
public record PlugAndChargeCertificateRecord(
        String id,
        String organizationId,
        PlugAndChargeCertificateKind kind,
        String subjectIdentity,
        String fingerprintSha256,
        String issuerFingerprintSha256,
        Instant notBefore,
        Instant notAfter,
        PlugAndChargeCertificateStatus status,
        boolean chainValid,
        boolean revoked,
        boolean productionActivated,
        String verificationNote,
        int version,
        Instant createdAt,
        Instant updatedAt
) {
    public PlugAndChargeCertificateRecord {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(organizationId, "organizationId");
        Objects.requireNonNull(kind, "kind");
        Objects.requireNonNull(subjectIdentity, "subjectIdentity");
        Objects.requireNonNull(fingerprintSha256, "fingerprintSha256");
        Objects.requireNonNull(issuerFingerprintSha256, "issuerFingerprintSha256");
        Objects.requireNonNull(notBefore, "notBefore");
        Objects.requireNonNull(notAfter, "notAfter");
        Objects.requireNonNull(status, "status");
        Objects.requireNonNull(verificationNote, "verificationNote");
        Objects.requireNonNull(createdAt, "createdAt");
        Objects.requireNonNull(updatedAt, "updatedAt");
        if (organizationId.isBlank() || subjectIdentity.isBlank()) {
            throw new IllegalArgumentException("organizationId and subjectIdentity must not be blank");
        }
        if (!fingerprintSha256.matches("[0-9a-f]{64}") || !issuerFingerprintSha256.matches("[0-9a-f]{64}")) {
            throw new IllegalArgumentException("fingerprints must be lowercase sha-256 hex");
        }
        if (!notAfter.isAfter(notBefore)) {
            throw new IllegalArgumentException("notAfter must be after notBefore");
        }
        if (productionActivated) {
            throw new IllegalArgumentException("production activation must stay false in this foundation");
        }
        if (version < 1) {
            throw new IllegalArgumentException("version must be >= 1");
        }
        if (verificationNote.isBlank()) {
            throw new IllegalArgumentException("verificationNote must not be blank");
        }
    }
}
