package com.voltgrid.operations.infrastructure.persistence.notification;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.Objects;

@Entity
@Table(name = "notification_outbox")
public class NotificationOutboxEntity {

    @Id
    @Column(name = "id", nullable = false, length = 64)
    private String id;

    @Column(name = "organization_id", nullable = false, length = 64)
    private String organizationId;

    @Column(name = "recipient_subject_id", nullable = false, length = 255)
    private String recipientSubjectId;

    @Column(name = "channel", nullable = false, length = 32)
    private String channel;

    @Column(name = "event_type", nullable = false, length = 64)
    private String eventType;

    @Column(name = "idempotency_key", nullable = false, length = 160)
    private String idempotencyKey;

    @Column(name = "locale", nullable = false, length = 16)
    private String locale;

    @Column(name = "template_key", nullable = false, length = 128)
    private String templateKey;

    @Column(name = "payload_redacted", nullable = false)
    private String payloadRedacted;

    @Column(name = "status", nullable = false, length = 32)
    private String status;

    @Column(name = "attempt_count", nullable = false)
    private int attemptCount;

    @Column(name = "last_error")
    private String lastError;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected NotificationOutboxEntity() {
    }

    public NotificationOutboxEntity(
            String id,
            String organizationId,
            String recipientSubjectId,
            String channel,
            String eventType,
            String idempotencyKey,
            String locale,
            String templateKey,
            String payloadRedacted,
            String status,
            int attemptCount,
            String lastError,
            Instant createdAt,
            Instant updatedAt
    ) {
        this.id = Objects.requireNonNull(id, "id");
        this.organizationId = Objects.requireNonNull(organizationId, "organizationId");
        this.recipientSubjectId = Objects.requireNonNull(recipientSubjectId, "recipientSubjectId");
        this.channel = Objects.requireNonNull(channel, "channel");
        this.eventType = Objects.requireNonNull(eventType, "eventType");
        this.idempotencyKey = Objects.requireNonNull(idempotencyKey, "idempotencyKey");
        this.locale = Objects.requireNonNull(locale, "locale");
        this.templateKey = Objects.requireNonNull(templateKey, "templateKey");
        this.payloadRedacted = Objects.requireNonNull(payloadRedacted, "payloadRedacted");
        this.status = Objects.requireNonNull(status, "status");
        this.attemptCount = attemptCount;
        this.lastError = lastError;
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt");
        this.updatedAt = Objects.requireNonNull(updatedAt, "updatedAt");
    }

    public String getId() {
        return id;
    }

    public String getOrganizationId() {
        return organizationId;
    }

    public String getRecipientSubjectId() {
        return recipientSubjectId;
    }

    public String getChannel() {
        return channel;
    }

    public String getEventType() {
        return eventType;
    }

    public String getIdempotencyKey() {
        return idempotencyKey;
    }

    public String getLocale() {
        return locale;
    }

    public String getTemplateKey() {
        return templateKey;
    }

    public String getPayloadRedacted() {
        return payloadRedacted;
    }

    public String getStatus() {
        return status;
    }

    public int getAttemptCount() {
        return attemptCount;
    }

    public String getLastError() {
        return lastError;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void applyUpdate(String status, int attemptCount, String lastError, Instant updatedAt) {
        this.status = Objects.requireNonNull(status, "status");
        this.attemptCount = attemptCount;
        this.lastError = lastError;
        this.updatedAt = Objects.requireNonNull(updatedAt, "updatedAt");
    }
}
