package com.voltgrid.station.infrastructure.persistence.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.Objects;

@Entity
@Table(name = "ocpi_credential_handshakes")
public class OcpiCredentialHandshakeEntity {

    @Id
    @Column(name = "id", nullable = false, length = 64)
    private String id;

    @Column(name = "organization_id", nullable = false, length = 64)
    private String organizationId;

    @Column(name = "role", nullable = false, length = 8)
    private String role;

    @Column(name = "partner_party_id", nullable = false, length = 64)
    private String partnerPartyId;

    @Column(name = "target_version", nullable = false, length = 16)
    private String targetVersion;

    @Column(name = "compat_221_requested", nullable = false)
    private boolean compat221Requested;

    @Column(name = "token_a_fingerprint_sha256", nullable = false, length = 64)
    private String tokenAFingerprintSha256;

    @Column(name = "token_c_fingerprint_sha256", length = 64)
    private String tokenCFingerprintSha256;

    @Column(name = "modules_advertised", nullable = false)
    private String modulesAdvertised;

    @Column(name = "modules_live_enabled", nullable = false)
    private String modulesLiveEnabled;

    @Column(name = "status", nullable = false, length = 32)
    private String status;

    @Column(name = "live_sync_authorized", nullable = false)
    private boolean liveSyncAuthorized;

    @Column(name = "note", nullable = false)
    private String note;

    @Column(name = "version", nullable = false)
    private int version;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected OcpiCredentialHandshakeEntity() {
    }

    public OcpiCredentialHandshakeEntity(
            String id,
            String organizationId,
            String role,
            String partnerPartyId,
            String targetVersion,
            boolean compat221Requested,
            String tokenAFingerprintSha256,
            String tokenCFingerprintSha256,
            String modulesAdvertised,
            String modulesLiveEnabled,
            String status,
            boolean liveSyncAuthorized,
            String note,
            int version,
            Instant createdAt,
            Instant updatedAt
    ) {
        this.id = Objects.requireNonNull(id, "id");
        this.organizationId = Objects.requireNonNull(organizationId, "organizationId");
        this.role = Objects.requireNonNull(role, "role");
        this.partnerPartyId = Objects.requireNonNull(partnerPartyId, "partnerPartyId");
        this.targetVersion = Objects.requireNonNull(targetVersion, "targetVersion");
        this.compat221Requested = compat221Requested;
        this.tokenAFingerprintSha256 = Objects.requireNonNull(tokenAFingerprintSha256, "tokenAFingerprintSha256");
        this.tokenCFingerprintSha256 = tokenCFingerprintSha256;
        this.modulesAdvertised = Objects.requireNonNull(modulesAdvertised, "modulesAdvertised");
        this.modulesLiveEnabled = Objects.requireNonNull(modulesLiveEnabled, "modulesLiveEnabled");
        this.status = Objects.requireNonNull(status, "status");
        this.liveSyncAuthorized = liveSyncAuthorized;
        this.note = Objects.requireNonNull(note, "note");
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

    public String getRole() {
        return role;
    }

    public String getPartnerPartyId() {
        return partnerPartyId;
    }

    public String getTargetVersion() {
        return targetVersion;
    }

    public boolean isCompat221Requested() {
        return compat221Requested;
    }

    public String getTokenAFingerprintSha256() {
        return tokenAFingerprintSha256;
    }

    public String getTokenCFingerprintSha256() {
        return tokenCFingerprintSha256;
    }

    public String getModulesAdvertised() {
        return modulesAdvertised;
    }

    public String getModulesLiveEnabled() {
        return modulesLiveEnabled;
    }

    public String getStatus() {
        return status;
    }

    public boolean isLiveSyncAuthorized() {
        return liveSyncAuthorized;
    }

    public String getNote() {
        return note;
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
            String role,
            String partnerPartyId,
            String targetVersion,
            boolean compat221Requested,
            String tokenAFingerprintSha256,
            String tokenCFingerprintSha256,
            String modulesAdvertised,
            String modulesLiveEnabled,
            String status,
            boolean liveSyncAuthorized,
            String note,
            int version,
            Instant updatedAt
    ) {
        this.role = Objects.requireNonNull(role, "role");
        this.partnerPartyId = Objects.requireNonNull(partnerPartyId, "partnerPartyId");
        this.targetVersion = Objects.requireNonNull(targetVersion, "targetVersion");
        this.compat221Requested = compat221Requested;
        this.tokenAFingerprintSha256 = Objects.requireNonNull(tokenAFingerprintSha256, "tokenAFingerprintSha256");
        this.tokenCFingerprintSha256 = tokenCFingerprintSha256;
        this.modulesAdvertised = Objects.requireNonNull(modulesAdvertised, "modulesAdvertised");
        this.modulesLiveEnabled = Objects.requireNonNull(modulesLiveEnabled, "modulesLiveEnabled");
        this.status = Objects.requireNonNull(status, "status");
        this.liveSyncAuthorized = liveSyncAuthorized;
        this.note = Objects.requireNonNull(note, "note");
        this.version = version;
        this.updatedAt = Objects.requireNonNull(updatedAt, "updatedAt");
    }
}
