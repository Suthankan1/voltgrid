package com.voltgrid.operations.api.graphql;

import com.voltgrid.operations.api.security.BearerTokenContext;
import com.voltgrid.operations.api.security.SecurityContext;
import com.voltgrid.operations.application.CollectionPosition;
import com.voltgrid.operations.application.notification.NotificationDispatchRequest;
import com.voltgrid.operations.application.notification.NotificationDispatchService;
import com.voltgrid.operations.application.notification.NotificationOutboxStore;
import com.voltgrid.operations.application.security.DeniedAuditClient;
import com.voltgrid.operations.domain.notification.NotificationChannel;
import com.voltgrid.operations.domain.notification.NotificationEventType;
import com.voltgrid.operations.domain.notification.NotificationPreference;
import com.voltgrid.operations.domain.security.AuthenticatedUser;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.web.server.ResponseStatusException;

import java.time.Clock;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * OPS-03 notification GraphQL surface.
 * PaidMessagingProviderMode stays DISABLED; SENT_LOCAL is not remote delivery.
 */
@Controller
public class NotificationGraphQlController {

    private final NotificationDispatchService dispatchService;
    private final NotificationOutboxStore outboxStore;
    private final DeniedAuditClient deniedAuditClient;
    private final Clock clock;
    private final CollectionCursor cursors;

    @Value("${voltgrid.security.require-auth:true}")
    private boolean requireAuth = true;

    public NotificationGraphQlController(
            NotificationDispatchService dispatchService,
            NotificationOutboxStore outboxStore,
            DeniedAuditClient deniedAuditClient,
            Clock clock,
            @Value("${voltgrid.operations.ticket-cursor-key:}") String cursorKey
    ) {
        this.dispatchService = dispatchService;
        this.outboxStore = outboxStore;
        this.deniedAuditClient = deniedAuditClient;
        this.clock = clock;
        this.cursors = new CollectionCursor(CollectionCursor.Field.NOTIFICATION_OUTBOX, cursorKey);
    }

    @QueryMapping
    public NotificationProviderStatusView notificationProviderStatus(@Argument String organizationId) {
        authorizedOrganization(organizationId, OperationsPermission.NOTIFICATION_READ);
        return NotificationProviderStatusView.current();
    }

    @QueryMapping
    public List<NotificationOutboxEntryView> notificationOutbox(@Argument String organizationId) {
        String org = authorizedOrganization(organizationId, OperationsPermission.NOTIFICATION_READ);
        return outboxStore.listByOrganization(org).stream()
                .map(NotificationOutboxEntryView::from)
                .toList();
    }

    @QueryMapping
    public CollectionCursor.Page<NotificationOutboxEntryView> notificationOutboxConnection(
            @Argument String organizationId, @Argument int first, @Argument String after) {
        String org = authorizedOrganization(organizationId, OperationsPermission.NOTIFICATION_READ);
        return cursors.page(org, first, after, (position, limit) -> outboxStore.listPage(org, position, limit),
                entry -> new CollectionPosition(entry.createdAt(), entry.id()), NotificationOutboxEntryView::from);
    }

    @MutationMapping
    public NotificationPreferenceView upsertNotificationPreference(
            @Argument UpsertNotificationPreferenceInput input
    ) {
        String org = authorizedOrganization(input.organizationId(), OperationsPermission.NOTIFICATION_MANAGE);
        if (input.optedIn() == null) {
            throw new IllegalArgumentException("optedIn is required");
        }
        String locale = (input.locale() == null || input.locale().isBlank()) ? "en" : input.locale().trim();
        NotificationPreference preference = new NotificationPreference(
                "npref_" + UUID.randomUUID().toString().replace("-", ""),
                org,
                input.recipientSubjectId().trim(),
                parseChannel(input.channel()),
                parseEventType(input.eventType()),
                input.optedIn(),
                locale,
                clock.instant()
        );
        return NotificationPreferenceView.from(dispatchService.upsertPreference(preference));
    }

    @MutationMapping
    public NotificationOutboxEntryView dispatchNotification(@Argument DispatchNotificationInput input) {
        String org = authorizedOrganization(input.organizationId(), OperationsPermission.NOTIFICATION_MANAGE);
        return NotificationOutboxEntryView.from(dispatchService.dispatch(new NotificationDispatchRequest(
                org,
                input.recipientSubjectId(),
                parseChannel(input.channel()),
                parseEventType(input.eventType()),
                input.locale(),
                input.templateKey(),
                parsePayloadEntries(input.payloadEntries()),
                input.eventId()
        )));
    }

    private String authorizedOrganization(String requestedOrganizationId, OperationsPermission permission) {
        AuthenticatedUser user = SecurityContext.get();
        if (user == null) {
            if (requireAuth) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Organization access denied");
            }
            if (requestedOrganizationId == null || requestedOrganizationId.isBlank()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "organizationId required");
            }
            return requestedOrganizationId;
        }
        if (requestedOrganizationId != null && !requestedOrganizationId.isBlank()
                && !requestedOrganizationId.equals(user.activeOrganizationId())) {
            deniedAuditClient.recordTenantDenial(
                    BearerTokenContext.get(),
                    requestedOrganizationId,
                    "OPS03_NOTIFICATION",
                    "Requested organization does not match active tenant context"
            );
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Organization access denied");
        }
        if (user.activeOrganizationId() == null || user.activeOrganizationId().isBlank()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Organization access denied");
        }
        permission.require(user, deniedAuditClient);
        return user.activeOrganizationId();
    }

    private static Map<String, String> parsePayloadEntries(List<String> entries) {
        if (entries == null || entries.isEmpty()) {
            return Map.of();
        }
        Map<String, String> parsed = new LinkedHashMap<>();
        for (String entry : entries) {
            if (entry == null || entry.isBlank()) {
                continue;
            }
            int idx = entry.indexOf('=');
            if (idx <= 0) {
                throw new IllegalArgumentException("payloadEntries must be key=value strings");
            }
            parsed.put(entry.substring(0, idx).trim(), entry.substring(idx + 1).trim());
        }
        return parsed;
    }

    private static NotificationChannel parseChannel(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new IllegalArgumentException("channel is required");
        }
        try {
            return NotificationChannel.valueOf(raw.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("Unsupported channel: " + raw);
        }
    }

    private static NotificationEventType parseEventType(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new IllegalArgumentException("eventType is required");
        }
        try {
            return NotificationEventType.valueOf(raw.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("Unsupported eventType: " + raw);
        }
    }
}
