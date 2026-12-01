package com.voltgrid.station.infrastructure.persistence.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.Objects;

@Entity
@Table(name = "partner_webhook_subscriptions")
public class PartnerWebhookSubscriptionEntity {

    @Id
    @Column(name = "id", nullable = false, length = 64)
    private String id;

    @Column(name = "organization_id", nullable = false, length = 64)
    private String organizationId;

    @Column(name = "client_id", nullable = false, length = 64)
    private String clientId;

    @Column(name = "target_url", nullable = false)
    private String targetUrl;

    @Column(name = "signing_secret_fingerprint_sha256", nullable = false, length = 64)
    private String signingSecretFingerprintSha256;

    @Column(name = "event_types", nullable = false)
    private String eventTypes;

    @Column(name = "status", nullable = false, length = 32)
    private String status;

    @Column(name = "live_delivery_authorized", nullable = false)
    private boolean liveDeliveryAuthorized;

    @Column(name = "note", nullable = false)
    private String note;

    @Column(name = "version", nullable = false)
    private int version;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected PartnerWebhookSubscriptionEntity() {
    }

    public PartnerWebhookSubscriptionEntity(
            String id,
            String organizationId,
            String clientId,
            String targetUrl,
            String signingSecretFingerprintSha256,
            String eventTypes,
            String status,
            boolean liveDeliveryAuthorized,
            String note,
            int version,
            Instant createdAt,
            Instant updatedAt
    ) {
        this.id = Objects.requireNonNull(id, "id");
        this.organizationId = Objects.requireNonNull(organizationId, "organizationId");
        this.clientId = Objects.requireNonNull(clientId, "clientId");
        this.targetUrl = Objects.requireNonNull(targetUrl, "targetUrl");
        this.signingSecretFingerprintSha256 = Objects.requireNonNull(
                signingSecretFingerprintSha256,
                "signingSecretFingerprintSha256"
        );
        this.eventTypes = Objects.requireNonNull(eventTypes, "eventTypes");
        this.status = Objects.requireNonNull(status, "status");
        this.liveDeliveryAuthorized = liveDeliveryAuthorized;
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

    public String getClientId() {
        return clientId;
    }

    public String getTargetUrl() {
        return targetUrl;
    }

    public String getSigningSecretFingerprintSha256() {
        return signingSecretFingerprintSha256;
    }

    public String getEventTypes() {
        return eventTypes;
    }

    public String getStatus() {
        return status;
    }

    public boolean isLiveDeliveryAuthorized() {
        return liveDeliveryAuthorized;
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
            String targetUrl,
            String signingSecretFingerprintSha256,
            String eventTypes,
            String status,
            boolean liveDeliveryAuthorized,
            String note,
            int version,
            Instant updatedAt
    ) {
        this.targetUrl = Objects.requireNonNull(targetUrl, "targetUrl");
        this.signingSecretFingerprintSha256 = Objects.requireNonNull(
                signingSecretFingerprintSha256,
                "signingSecretFingerprintSha256"
        );
        this.eventTypes = Objects.requireNonNull(eventTypes, "eventTypes");
        this.status = Objects.requireNonNull(status, "status");
        this.liveDeliveryAuthorized = liveDeliveryAuthorized;
        this.note = Objects.requireNonNull(note, "note");
        this.version = version;
        this.updatedAt = Objects.requireNonNull(updatedAt, "updatedAt");
    }
}
