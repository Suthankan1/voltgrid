package com.voltgrid.operations.domain.notification;

import java.time.Instant;
import java.util.Objects;

public record NotificationOutboxEntry(
        String id,
        String organizationId,
        String recipientSubjectId,
        NotificationChannel channel,
        NotificationEventType eventType,
        String idempotencyKey,
        String locale,
        String templateKey,
        String payloadRedacted,
        NotificationDeliveryStatus status,
        int attemptCount,
        String lastError,
        Instant createdAt,
        Instant updatedAt
) {
    public NotificationOutboxEntry {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(organizationId, "organizationId");
        Objects.requireNonNull(recipientSubjectId, "recipientSubjectId");
        Objects.requireNonNull(channel, "channel");
        Objects.requireNonNull(eventType, "eventType");
        Objects.requireNonNull(idempotencyKey, "idempotencyKey");
        Objects.requireNonNull(locale, "locale");
        Objects.requireNonNull(templateKey, "templateKey");
        Objects.requireNonNull(payloadRedacted, "payloadRedacted");
        Objects.requireNonNull(status, "status");
        Objects.requireNonNull(createdAt, "createdAt");
        Objects.requireNonNull(updatedAt, "updatedAt");
    }

    public NotificationOutboxEntry withStatus(
            NotificationDeliveryStatus status,
            int attemptCount,
            String lastError,
            Instant updatedAt
    ) {
        return new NotificationOutboxEntry(
                id, organizationId, recipientSubjectId, channel, eventType, idempotencyKey,
                locale, templateKey, payloadRedacted, status, attemptCount, lastError, createdAt, updatedAt
        );
    }
}
