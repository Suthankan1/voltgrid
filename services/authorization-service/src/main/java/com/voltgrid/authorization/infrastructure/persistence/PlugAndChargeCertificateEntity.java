package com.voltgrid.authorization.infrastructure.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.Objects;

@Entity
@Table(name = "plug_and_charge_certificates")
public class PlugAndChargeCertificateEntity {

    @Id
    @Column(name = "id", nullable = false, length = 64)
    private String id;

    @Column(name = "organization_id", nullable = false, length = 64)
    private String organizationId;

    @Column(name = "kind", nullable = false, length = 16)
    private String kind;

    @Column(name = "subject_identity", nullable = false, length = 255)
    private String subjectIdentity;

    @Column(name = "fingerprint_sha256", nullable = false, length = 64, unique = true)
    private String fingerprintSha256;

    @Column(name = "issuer_fingerprint_sha256", nullable = false, length = 64)
    private String issuerFingerprintSha256;

    @Column(name = "not_before", nullable = false)
    private Instant notBefore;

    @Column(name = "not_after", nullable = false)
    private Instant notAfter;

    @Column(name = "status", nullable = false, length = 32)
    private String status;

    @Column(name = "chain_valid", nullable = false)
    private boolean chainValid;

    @Column(name = "revoked", nullable = false)
    private boolean revoked;

    @Column(name = "production_activated", nullable = false)
    private boolean productionActivated;

    @Column(name = "verification_note", nullable = false)
    private String verificationNote;

    @Column(name = "version", nullable = false)
    private int version;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected PlugAndChargeCertificateEntity() {
    }

    public PlugAndChargeCertificateEntity(
            String id,
            String organizationId,
            String kind,
            String subjectIdentity,
            String fingerprintSha256,
            String issuerFingerprintSha256,
            Instant notBefore,
            Instant notAfter,
            String status,
            boolean chainValid,
            boolean revoked,
            boolean productionActivated,
            String verificationNote,
            int version,
            Instant createdAt,
            Instant updatedAt
    ) {
        this.id = Objects.requireNonNull(id, "id");
        this.organizationId = Objects.requireNonNull(organizationId, "organizationId");
        this.kind = Objects.requireNonNull(kind, "kind");
        this.subjectIdentity = Objects.requireNonNull(subjectIdentity, "subjectIdentity");
        this.fingerprintSha256 = Objects.requireNonNull(fingerprintSha256, "fingerprintSha256");
        this.issuerFingerprintSha256 = Objects.requireNonNull(issuerFingerprintSha256, "issuerFingerprintSha256");
        this.notBefore = Objects.requireNonNull(notBefore, "notBefore");
        this.notAfter = Objects.requireNonNull(notAfter, "notAfter");
        this.status = Objects.requireNonNull(status, "status");
        this.chainValid = chainValid;
        this.revoked = revoked;
        this.productionActivated = productionActivated;
        this.verificationNote = Objects.requireNonNull(verificationNote, "verificationNote");
        this.version = version;
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt");
        this.updatedAt = Objects.requireNonNull(updatedAt, "updatedAt");
    }

    public String getId() {
        return id;
    }

    public String getOrganizationId() {
        return organizationId;
    }

    public String getKind() {
        return kind;
    }

    public String getSubjectIdentity() {
        return subjectIdentity;
    }

    public String getFingerprintSha256() {
        return fingerprintSha256;
    }

    public String getIssuerFingerprintSha256() {
        return issuerFingerprintSha256;
    }

    public Instant getNotBefore() {
        return notBefore;
    }

    public Instant getNotAfter() {
        return notAfter;
    }

    public String getStatus() {
        return status;
    }

    public boolean isChainValid() {
        return chainValid;
    }

    public boolean isRevoked() {
        return revoked;
    }

    public boolean isProductionActivated() {
        return productionActivated;
    }

    public String getVerificationNote() {
        return verificationNote;
    }

    public int getVersion() {
        return version;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void replaceMutableState(
            String status,
            boolean chainValid,
            boolean revoked,
            boolean productionActivated,
            String verificationNote,
            int version,
            Instant updatedAt
    ) {
        this.status = Objects.requireNonNull(status, "status");
        this.chainValid = chainValid;
        this.revoked = revoked;
        this.productionActivated = productionActivated;
        this.verificationNote = Objects.requireNonNull(verificationNote, "verificationNote");
        this.version = version;
        this.updatedAt = Objects.requireNonNull(updatedAt, "updatedAt");
    }
}
