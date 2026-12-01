package com.voltgrid.operations.application.notification;

import com.voltgrid.operations.domain.notification.NotificationChannel;
import com.voltgrid.operations.domain.notification.NotificationEventType;
import com.voltgrid.operations.domain.notification.NotificationPreference;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Unit-test store only. Production wiring uses
 * {@link com.voltgrid.operations.infrastructure.persistence.notification.JpaNotificationPreferenceStore}.
 */
public class InMemoryNotificationPreferenceStore implements NotificationPreferenceStore {

    private final Map<String, NotificationPreference> byKey = new ConcurrentHashMap<>();

    @Override
    public Optional<NotificationPreference> find(
            String organizationId,
            String recipientSubjectId,
            NotificationChannel channel,
            NotificationEventType eventType
    ) {
        return Optional.ofNullable(byKey.get(key(organizationId, recipientSubjectId, channel, eventType)));
    }

    @Override
    public void upsert(NotificationPreference preference) {
        byKey.put(
                key(preference.organizationId(), preference.recipientSubjectId(),
                        preference.channel(), preference.eventType()),
                preference
        );
    }

    private static String key(
            String organizationId,
            String recipientSubjectId,
            NotificationChannel channel,
            NotificationEventType eventType
    ) {
        return organizationId + "|" + recipientSubjectId + "|" + channel + "|" + eventType;
    }
}
