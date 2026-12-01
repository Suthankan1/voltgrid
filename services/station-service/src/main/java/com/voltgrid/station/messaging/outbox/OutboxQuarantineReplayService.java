package com.voltgrid.station.messaging.outbox;

import com.voltgrid.station.application.security.AdministrativeAuditService;
import com.voltgrid.station.application.security.TenantAccessDeniedException;
import com.voltgrid.station.api.security.SecurityContext;
import com.voltgrid.station.domain.security.AuthenticatedUser;
import com.voltgrid.station.domain.security.Role;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;
import java.util.UUID;

/**
 * Authorized operator control plane for replaying quarantined outbox events.
 * Quarantine is durable in {@code outbox_events} ({@code retry_count >= 5});
 * replay clears retry state for a single event and appends an administrative audit row.
 */
@Service
public class OutboxQuarantineReplayService {

    private final OutboxEventRepository outboxEventRepository;
    private final AdministrativeAuditService auditService;

    public OutboxQuarantineReplayService(
            OutboxEventRepository outboxEventRepository,
            AdministrativeAuditService auditService
    ) {
        this.outboxEventRepository = outboxEventRepository;
        this.auditService = auditService;
    }

    @Transactional
    public boolean requeueQuarantinedEvent(UUID eventId) {
        AuthenticatedUser user = SecurityContext.get();
        if (user == null || !user.roles().contains(Role.PLATFORM_ADMIN.name())) {
            String actorId = user != null ? user.userId() : "ANONYMOUS";
            String organizationId = user != null && user.activeOrganizationId() != null
                    ? user.activeOrganizationId()
                    : "UNKNOWN";
            auditService.recordDeniedEvent(
                    "OUTBOX_REQUEUE_DENIED",
                    actorId,
                    "USER",
                    organizationId,
                    "OUTBOX_EVENT",
                    eventId != null ? eventId.toString() : null,
                    "REQUEUE",
                    "Platform administration permission required",
                    null
            );
            throw new TenantAccessDeniedException(
                    "Platform administration permission required"
            );
        }

        if (eventId == null) {
            throw new IllegalArgumentException("eventId must not be null");
        }

        var existing = outboxEventRepository.findById(eventId).orElseThrow(
                () -> new IllegalArgumentException("Outbox event not found: " + eventId)
        );

        if (existing.getPublishedAt() != null) {
            throw new IllegalArgumentException(
                    "Outbox event already published: " + eventId
            );
        }

        if (existing.getRetryCount() < 5) {
            throw new IllegalArgumentException(
                    "Outbox event is not quarantined: " + eventId
            );
        }

        int updated = outboxEventRepository.resetQuarantinedEvent(eventId);
        if (updated != 1) {
            throw new IllegalStateException(
                    "Failed to requeue quarantined outbox event: " + eventId
            );
        }

        String organizationId = user.activeOrganizationId() != null
                ? user.activeOrganizationId()
                : "platform";

        auditService.recordEvent(
                "OUTBOX_EVENT_REQUEUED",
                user.userId(),
                "USER",
                organizationId,
                "OUTBOX_EVENT",
                eventId.toString(),
                "REQUEUE",
                "SUCCESS",
                null,
                AdministrativeAuditService.metadata(Map.of(
                        "outboxEventId", eventId.toString(),
                        "aggregateId", existing.getAggregateId(),
                        "action", "single-event-requeue"
                ))
        );

        return true;
    }
}
