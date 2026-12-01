package com.voltgrid.operations.infrastructure.persistence.notification;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.Objects;

@Entity
@Table(name = "notification_preferences")
public class NotificationPreferenceEntity {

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

    @Column(name = "opted_in", nullable = false)
    private boolean optedIn;

    @Column(name = "locale", nullable = false, length = 16)
    private String locale;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected NotificationPreferenceEntity() {
    }

    public NotificationPreferenceEntity(
            String id,
            String organizationId,
            String recipientSubjectId,
            String channel,
            String eventType,
            boolean optedIn,
            String locale,
            Instant updatedAt
    ) {
        this.id = Objects.requireNonNull(id, "id");
        this.organizationId = Objects.requireNonNull(organizationId, "organizationId");
        this.recipientSubjectId = Objects.requireNonNull(recipientSubjectId, "recipientSubjectId");
        this.channel = Objects.requireNonNull(channel, "channel");
        this.eventType = Objects.requireNonNull(eventType, "eventType");
        this.optedIn = optedIn;
        this.locale = Objects.requireNonNull(locale, "locale");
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

    public boolean isOptedIn() {
        return optedIn;
    }

    public String getLocale() {
        return locale;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void replaceState(boolean optedIn, String locale, Instant updatedAt) {
        this.optedIn = optedIn;
        this.locale = Objects.requireNonNull(locale, "locale");
        this.updatedAt = Objects.requireNonNull(updatedAt, "updatedAt");
    }
}
