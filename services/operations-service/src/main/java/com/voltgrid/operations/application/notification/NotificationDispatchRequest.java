package com.voltgrid.operations.application.notification;

import com.voltgrid.operations.domain.notification.NotificationChannel;
import com.voltgrid.operations.domain.notification.NotificationEventType;

import java.util.Map;

public record NotificationDispatchRequest(
        String organizationId,
        String recipientSubjectId,
        NotificationChannel channel,
        NotificationEventType eventType,
        String locale,
        String templateKey,
        Map<String, String> payload,
        String eventId
) {
}
