package com.voltgrid.operations.application.notification;

import com.voltgrid.operations.domain.notification.NotificationChannel;
import com.voltgrid.operations.domain.notification.NotificationEventType;
import com.voltgrid.operations.domain.notification.NotificationPreference;

import java.util.Optional;

public interface NotificationPreferenceStore {
    Optional<NotificationPreference> find(
            String organizationId,
            String recipientSubjectId,
            NotificationChannel channel,
            NotificationEventType eventType
    );

    void upsert(NotificationPreference preference);
}
