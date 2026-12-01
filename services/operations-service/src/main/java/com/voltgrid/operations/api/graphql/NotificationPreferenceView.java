package com.voltgrid.operations.api.graphql;

import com.voltgrid.operations.domain.notification.NotificationPreference;

public record NotificationPreferenceView(
        String id,
        String organizationId,
        String recipientSubjectId,
        String channel,
        String eventType,
        boolean optedIn,
        String locale,
        String updatedAt
) {
    public static NotificationPreferenceView from(NotificationPreference preference) {
        return new NotificationPreferenceView(
                preference.id(),
                preference.organizationId(),
                preference.recipientSubjectId(),
                preference.channel().name(),
                preference.eventType().name(),
                preference.optedIn(),
                preference.locale(),
                preference.updatedAt().toString()
        );
    }
}
