package com.voltgrid.station.infrastructure.persistence.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.Objects;

@Entity
@Table(name = "partner_api_clients")
public class PartnerApiClientEntity {

    @Id
    @Column(name = "id", nullable = false, length = 64)
    private String id;

    @Column(name = "organization_id", nullable = false, length = 64)
    private String organizationId;

    @Column(name = "client_key_id", nullable = false, length = 128)
    private String clientKeyId;

    @Column(name = "key_fingerprint_sha256", nullable = false, length = 64)
    private String keyFingerprintSha256;

    @Column(name = "scopes", nullable = false)
    private String scopes;

    @Column(name = "quota_per_minute", nullable = false)
    private int quotaPerMinute;

    @Column(name = "status", nullable = false, length = 32)
    private String status;

    @Column(name = "live_traffic_authorized", nullable = false)
    private boolean liveTrafficAuthorized;

    @Column(name = "note", nullable = false)
    private String note;

    @Column(name = "version", nullable = false)
    private int version;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected PartnerApiClientEntity() {
    }

    public PartnerApiClientEntity(
            String id,
            String organizationId,
            String clientKeyId,
            String keyFingerprintSha256,
            String scopes,
            int quotaPerMinute,
            String status,
            boolean liveTrafficAuthorized,
            String note,
            int version,
            Instant createdAt,
            Instant updatedAt
    ) {
        this.id = Objects.requireNonNull(id, "id");
        this.organizationId = Objects.requireNonNull(organizationId, "organizationId");
        this.clientKeyId = Objects.requireNonNull(clientKeyId, "clientKeyId");
        this.keyFingerprintSha256 = Objects.requireNonNull(keyFingerprintSha256, "keyFingerprintSha256");
        this.scopes = Objects.requireNonNull(scopes, "scopes");
        this.quotaPerMinute = quotaPerMinute;
        this.status = Objects.requireNonNull(status, "status");
        this.liveTrafficAuthorized = liveTrafficAuthorized;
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

    public String getClientKeyId() {
        return clientKeyId;
    }

    public String getKeyFingerprintSha256() {
        return keyFingerprintSha256;
    }

    public String getScopes() {
        return scopes;
    }

    public int getQuotaPerMinute() {
        return quotaPerMinute;
    }

    public String getStatus() {
        return status;
    }

    public boolean isLiveTrafficAuthorized() {
        return liveTrafficAuthorized;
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
            String clientKeyId,
            String keyFingerprintSha256,
            String scopes,
            int quotaPerMinute,
            String status,
            boolean liveTrafficAuthorized,
            String note,
            int version,
            Instant updatedAt
    ) {
        this.clientKeyId = Objects.requireNonNull(clientKeyId, "clientKeyId");
        this.keyFingerprintSha256 = Objects.requireNonNull(keyFingerprintSha256, "keyFingerprintSha256");
        this.scopes = Objects.requireNonNull(scopes, "scopes");
        this.quotaPerMinute = quotaPerMinute;
        this.status = Objects.requireNonNull(status, "status");
        this.liveTrafficAuthorized = liveTrafficAuthorized;
        this.note = Objects.requireNonNull(note, "note");
        this.version = version;
        this.updatedAt = Objects.requireNonNull(updatedAt, "updatedAt");
    }
}
