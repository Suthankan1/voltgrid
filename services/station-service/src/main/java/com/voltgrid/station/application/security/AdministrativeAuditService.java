package com.voltgrid.station.application.security;

import com.voltgrid.station.infrastructure.persistence.jpa.AdministrativeAuditEventEntity;
import com.voltgrid.station.infrastructure.persistence.jpa.AdministrativeAuditEventJpaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
public class AdministrativeAuditService {

    private static final JsonMapper JSON = JsonMapper.builder().build();
    private static final Set<String> METADATA_FIELDS = Set.of(
            "stationId", "userId", "role", "newRole", "previousOrganizationId", "siteId", "action", "reason",
            "tariffVersionId", "quoteId", "receiptId", "refundId", "providerEventId",
            "outboxEventId", "aggregateId"
    );

    private final AdministrativeAuditEventJpaRepository auditRepository;

    public AdministrativeAuditService(AdministrativeAuditEventJpaRepository auditRepository) {
        this.auditRepository = auditRepository;
    }

    @Transactional
    public AdministrativeAuditEventEntity recordEvent(
            String eventType,
            String actorId,
            String actorType,
            String organizationId,
            String resourceType,
            String resourceId,
            String action,
            String outcome,
            String correlationId,
            String metadata
    ) {
        String eventId = "audit_" + UUID.randomUUID().toString().replace("-", "");
        String sanitizedMetadata = redactSensitiveData(metadata);

        var event = new AdministrativeAuditEventEntity(
                eventId,
                organizationId,
                eventType,
                actorId != null ? actorId : "SYSTEM",
                actorType != null ? actorType : "USER",
                resourceType,
                resourceId,
                action,
                outcome != null ? outcome : "SUCCESS",
                correlationId,
                sanitizedMetadata
        );

        return auditRepository.save(event);
    }

    /**
     * Denied administrative attempts must survive an outer mutation rollback.
     * A denied write that leaves tenant state unchanged still needs an append-only audit row.
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public AdministrativeAuditEventEntity recordDeniedEvent(
            String eventType,
            String actorId,
            String actorType,
            String organizationId,
            String resourceType,
            String resourceId,
            String action,
            String reason,
            String correlationId
    ) {
        String eventId = "audit_" + UUID.randomUUID().toString().replace("-", "");
        var event = new AdministrativeAuditEventEntity(
                eventId,
                organizationId != null && !organizationId.isBlank() ? organizationId : "UNKNOWN",
                eventType,
                actorId != null ? actorId : "SYSTEM",
                actorType != null ? actorType : "USER",
                resourceType,
                resourceId != null ? resourceId : organizationId,
                action,
                "DENIED",
                correlationId,
                metadata(Map.of("reason", reason != null ? reason : "Access Denied"))
        );
        return auditRepository.save(event);
    }

    public Page<AdministrativeAuditEventEntity> findEvents(String organizationId, int page, int size) {
        int boundedSize = com.voltgrid.station.application.PageBounds.requirePageSize(size);
        int boundedPage = com.voltgrid.station.application.PageBounds.requirePage(page);
        return auditRepository.findByOrganizationIdOrderByCreatedAtDesc(
                organizationId,
                PageRequest.of(boundedPage, boundedSize)
        );
    }

    public static String metadata(Map<String, String> fields) {
        return JSON.writeValueAsString(fields);
    }

    private String redactSensitiveData(String json) {
        if (json == null || json.isBlank()) return "{}";
        try {
            var tree = JSON.readTree(json);
            if (!tree.isObject()) return "{}";

            Map<String, String> sanitized = new LinkedHashMap<>();
            for (var field : tree.properties()) {
                if (METADATA_FIELDS.contains(field.getKey()) && field.getValue().isString()) {
                    sanitized.put(field.getKey(), field.getValue().asString());
                } else {
                    sanitized.put("redacted", "[REDACTED]");
                }
            }
            return metadata(sanitized);
        } catch (JacksonException invalidMetadata) {
            return "{}";
        }
    }
}
