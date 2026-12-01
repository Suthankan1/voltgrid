package com.voltgrid.operations.api.graphql;

public record DispatchNotificationInput(
        String organizationId,
        String recipientSubjectId,
        String channel,
        String eventType,
        String eventId,
        String locale,
        String templateKey,
        /** Optional entries as "key=value"; sensitive keys are redacted server-side. */
        java.util.List<String> payloadEntries
) {
}
