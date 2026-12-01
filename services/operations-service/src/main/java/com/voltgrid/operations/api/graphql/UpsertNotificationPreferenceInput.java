package com.voltgrid.operations.api.graphql;

public record UpsertNotificationPreferenceInput(
        String organizationId,
        String recipientSubjectId,
        String channel,
        String eventType,
        Boolean optedIn,
        String locale
) {
}
