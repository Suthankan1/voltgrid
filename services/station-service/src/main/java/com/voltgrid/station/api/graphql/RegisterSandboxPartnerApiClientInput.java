package com.voltgrid.station.api.graphql;

import java.util.List;

public record RegisterSandboxPartnerApiClientInput(
        String organizationId,
        String clientKeyId,
        String rawApiKeyMaterial,
        List<String> scopes,
        Integer quotaPerMinute,
        String idempotencyKey
) {
}
