package com.voltgrid.operations.api.graphql;

import com.voltgrid.operations.application.notification.NotificationDispatchService;
import com.voltgrid.operations.domain.notification.NotificationOutboxEntry;

public record NotificationOutboxEntryView(
        String id,
        String organizationId,
        String recipientSubjectId,
        String channel,
        String eventType,
        String locale,
        String templateKey,
        String payloadRedacted,
        String status,
        int attemptCount,
        String lastError,
        String createdAt,
        String updatedAt,
        boolean remoteDeliveryClaimed,
        String paidProviderMode
) {
    public static NotificationOutboxEntryView from(NotificationOutboxEntry entry) {
        return new NotificationOutboxEntryView(
                entry.id(),
                entry.organizationId(),
                entry.recipientSubjectId(),
                entry.channel().name(),
                entry.eventType().name(),
                entry.locale(),
                entry.templateKey(),
                entry.payloadRedacted(),
                entry.status().name(),
                entry.attemptCount(),
                entry.lastError(),
                entry.createdAt().toString(),
                entry.updatedAt().toString(),
                false,
                NotificationDispatchService.PAID_PROVIDER_MODE.name()
        );
    }
}
