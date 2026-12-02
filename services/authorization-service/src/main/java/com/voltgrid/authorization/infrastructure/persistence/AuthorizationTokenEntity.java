package com.voltgrid.authorization.infrastructure.persistence;

import com.voltgrid.authorization.domain.AuthorizationTokenStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "authorization_tokens")
public class AuthorizationTokenEntity {

    public static final String UNSCOPED_LEGACY_ORGANIZATION = "org_unscoped_legacy";

    @Id
    private UUID id;

    @Column(
            name = "token_fingerprint",
            nullable = false,
            unique = true,
            length = 64
    )
    private String tokenFingerprint;

    @Enumerated(EnumType.STRING)
    @Column(
            name = "status",
            nullable = false,
            length = 16
    )
    private AuthorizationTokenStatus status;

    @Column(name = "expires_at")
    private Instant expiresAt;

    @Column(
            name = "key_version",
            nullable = false,
            length = 32
    )
    private String keyVersion = "v1";

    @Column(
            name = "organization_id",
            nullable = false,
            length = 64
    )
    private String organizationId = UNSCOPED_LEGACY_ORGANIZATION;

    @Column(name = "assigned_user_id", length = 128)
    private String assignedUserId;

    @Column(name = "assigned_vehicle_id", length = 128)
    private String assignedVehicleId;

    @Column(name = "display_label", length = 128)
    private String displayLabel;

    @Column(name = "token_suffix", length = 8)
    private String tokenSuffix;

    @Column(name = "revoked_at")
    private Instant revokedAt;

    @Column(
            name = "created_at",
            nullable = false
    )
    private Instant createdAt;

    @Column(
            name = "updated_at",
            nullable = false
    )
    private Instant updatedAt;

    @Version
    @Column(name = "row_version", nullable = false)
    private long rowVersion;

    protected AuthorizationTokenEntity() {
    }

    public AuthorizationTokenEntity(
            UUID id,
            String tokenFingerprint,
            AuthorizationTokenStatus status,
            Instant expiresAt,
            Instant createdAt,
            Instant updatedAt
    ) {
        this(id, tokenFingerprint, status, expiresAt, "v1", UNSCOPED_LEGACY_ORGANIZATION,
                null, null, null, null, null, createdAt, updatedAt);
    }

    public AuthorizationTokenEntity(
            UUID id,
            String tokenFingerprint,
            AuthorizationTokenStatus status,
            Instant expiresAt,
            String keyVersion,
            Instant createdAt,
            Instant updatedAt
    ) {
        this(id, tokenFingerprint, status, expiresAt, keyVersion, UNSCOPED_LEGACY_ORGANIZATION,
                null, null, null, null, null, createdAt, updatedAt);
    }

    public AuthorizationTokenEntity(
            UUID id,
            String tokenFingerprint,
            AuthorizationTokenStatus status,
            Instant expiresAt,
            String keyVersion,
            String organizationId,
            String assignedUserId,
            String assignedVehicleId,
            String displayLabel,
            String tokenSuffix,
            Instant revokedAt,
            Instant createdAt,
            Instant updatedAt
    ) {
        this.id = id;
        this.tokenFingerprint = tokenFingerprint;
        this.status = status;
        this.expiresAt = expiresAt;
        this.keyVersion = (keyVersion != null && !keyVersion.isBlank()) ? keyVersion : "v1";
        this.organizationId = (organizationId != null && !organizationId.isBlank())
                ? organizationId
                : UNSCOPED_LEGACY_ORGANIZATION;
        this.assignedUserId = assignedUserId;
        this.assignedVehicleId = assignedVehicleId;
        this.displayLabel = displayLabel;
        this.tokenSuffix = tokenSuffix;
        this.revokedAt = revokedAt;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public UUID getId() {
        return id;
    }

    public String getTokenFingerprint() {
        return tokenFingerprint;
    }

    public void setTokenFingerprint(String tokenFingerprint) {
        this.tokenFingerprint = tokenFingerprint;
    }

    public AuthorizationTokenStatus getStatus() {
        return status;
    }

    public void setStatus(AuthorizationTokenStatus status) {
        this.status = status;
    }

    public Instant getExpiresAt() {
        return expiresAt;
    }

    public String getKeyVersion() {
        return keyVersion;
    }

    public void setKeyVersion(String keyVersion) {
        this.keyVersion = keyVersion;
    }

    public String getOrganizationId() {
        return organizationId;
    }

    public String getAssignedUserId() {
        return assignedUserId;
    }

    public void setAssignedUserId(String assignedUserId) {
        this.assignedUserId = assignedUserId;
    }

    public String getAssignedVehicleId() {
        return assignedVehicleId;
    }

    public void setAssignedVehicleId(String assignedVehicleId) {
        this.assignedVehicleId = assignedVehicleId;
    }

    public String getDisplayLabel() {
        return displayLabel;
    }

    public String getTokenSuffix() {
        return tokenSuffix;
    }

    public Instant getRevokedAt() {
        return revokedAt;
    }

    public void setRevokedAt(Instant revokedAt) {
        this.revokedAt = revokedAt;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Instant updatedAt) {
        this.updatedAt = updatedAt;
    }

    public long getRowVersion() {
        return rowVersion;
    }
}
