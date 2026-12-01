package com.voltgrid.operations.domain.notification;

import java.time.Instant;
import java.util.Objects;

public record NotificationPreference(
        String id,
        String organizationId,
        String recipientSubjectId,
        NotificationChannel channel,
        NotificationEventType eventType,
        boolean optedIn,
        String locale,
        Instant updatedAt
) {
    public NotificationPreference {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(organizationId, "organizationId");
        Objects.requireNonNull(recipientSubjectId, "recipientSubjectId");
        Objects.requireNonNull(channel, "channel");
        Objects.requireNonNull(eventType, "eventType");
        Objects.requireNonNull(locale, "locale");
        Objects.requireNonNull(updatedAt, "updatedAt");
    }
}
