package com.voltgrid.operations.application.security;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.time.Duration;
import java.util.Map;

/**
 * Forwards Operations-local denied administrative attempts to Station's append-only audit log.
 * Membership 403s already produce Station {@code ORGANIZATION_ACCESS_DENIED} via organization-access.
 */
@Component
public class DeniedAuditClient {

    private static final Logger log = LoggerFactory.getLogger(DeniedAuditClient.class);

    private final RestClient stationAccess;

    public DeniedAuditClient(
            @Value("${voltgrid.station-access-base-url:http://localhost:8081}") String stationAccessUrl
    ) {
        var requests = new SimpleClientHttpRequestFactory();
        requests.setConnectTimeout(Duration.ofSeconds(2));
        requests.setReadTimeout(Duration.ofSeconds(2));
        this.stationAccess = RestClient.builder().baseUrl(stationAccessUrl).requestFactory(requests).build();
    }

    public void recordTenantDenial(String bearerToken, String organizationId, String action, String reason) {
        if (bearerToken == null || bearerToken.isBlank() || organizationId == null || organizationId.isBlank()) {
            return;
        }
        try {
            stationAccess.post()
                    .uri("/api/operator/denied-audit")
                    .contentType(MediaType.APPLICATION_JSON)
                    .headers(headers -> headers.setBearerAuth(stripBearer(bearerToken)))
                    .body(Map.of(
                            "eventType", "OPERATIONS_TENANT_ACCESS_DENIED",
                            "organizationId", organizationId,
                            "resourceType", "ORGANIZATION",
                            "resourceId", organizationId,
                            "action", action,
                            "reason", reason != null ? reason : "Organization access denied"
                    ))
                    .retrieve()
                    .toBodilessEntity();
        } catch (RestClientException exception) {
            // Denial responses must still fail closed even if audit ingest is unavailable.
            log.warn("Unable to forward Operations denied audit for organization {}: {}",
                    organizationId, exception.toString());
        }
    }

    private static String stripBearer(String authorization) {
        return authorization.regionMatches(true, 0, "Bearer ", 0, 7)
                ? authorization.substring(7).trim()
                : authorization.trim();
    }
}
