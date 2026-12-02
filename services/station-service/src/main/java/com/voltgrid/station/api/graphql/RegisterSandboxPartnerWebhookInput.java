package com.voltgrid.station.api.graphql;

import java.util.List;

public record RegisterSandboxPartnerWebhookInput(
        String organizationId,
        String clientId,
        String targetUrl,
        String rawSigningSecret,
        List<String> eventTypes,
        String idempotencyKey
) {
}
