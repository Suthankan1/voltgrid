package com.voltgrid.operations.application.notification;

import com.voltgrid.operations.domain.notification.NotificationDeliveryStatus;
import com.voltgrid.operations.domain.notification.NotificationOutboxEntry;
import com.voltgrid.operations.domain.notification.NotificationPreference;
import com.voltgrid.operations.domain.notification.PaidMessagingProviderMode;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * OPS-03 notification dispatch foundation.
 * Paid providers DISABLED; local capture only; never claim remote delivery from enqueue.
 */
@Service
public class NotificationDispatchService {

    public static final PaidMessagingProviderMode PAID_PROVIDER_MODE = PaidMessagingProviderMode.DISABLED;
    private static final Set<String> BLOCKED_PAYLOAD_KEYS = Set.of(
            "password", "token", "cardNumber", "cvv", "authorizationToken", "paymentIntentId"
    );

    private final NotificationPreferenceStore preferences;
    private final NotificationOutboxStore outbox;
    private final NotificationDeliveryAdapter deliveryAdapter;
    private final Clock clock;

    public NotificationDispatchService(
            NotificationPreferenceStore preferences,
            NotificationOutboxStore outbox,
            NotificationDeliveryAdapter deliveryAdapter,
            Clock clock
    ) {
        this.preferences = preferences;
        this.outbox = outbox;
        this.deliveryAdapter = deliveryAdapter;
        this.clock = clock;
    }

    public PaidMessagingProviderMode paidProviderMode() {
        return PAID_PROVIDER_MODE;
    }

    public NotificationPreference upsertPreference(NotificationPreference preference) {
        Objects.requireNonNull(preference, "preference");
        preferences.upsert(preference);
        return preference;
    }

    public NotificationOutboxEntry dispatch(NotificationDispatchRequest request) {
        Objects.requireNonNull(request, "request");
        requireNonBlank(request.organizationId(), "organizationId");
        requireNonBlank(request.recipientSubjectId(), "recipientSubjectId");
        requireNonBlank(request.eventId(), "eventId");
        Objects.requireNonNull(request.channel(), "channel");
        Objects.requireNonNull(request.eventType(), "eventType");

        String idempotencyKey = request.eventType().name() + "|"
                + request.recipientSubjectId() + "|"
                + request.channel().name() + "|"
                + request.eventId();

        Optional<NotificationOutboxEntry> existing = outbox.findByIdempotencyKey(
                request.organizationId(), idempotencyKey
        );
        if (existing.isPresent()) {
            return existing.get();
        }

        Instant now = clock.instant();
        String redacted = redactPayload(request.payload());
        String locale = (request.locale() == null || request.locale().isBlank())
                ? "en"
                : request.locale().trim().toLowerCase(Locale.ROOT);
        String template = (request.templateKey() == null || request.templateKey().isBlank())
                ? "notify." + request.eventType().name().toLowerCase(Locale.ROOT)
                : request.templateKey().trim();

        Optional<NotificationPreference> preference = preferences.find(
                request.organizationId(),
                request.recipientSubjectId(),
                request.channel(),
                request.eventType()
        );
        boolean optedIn = preference.map(NotificationPreference::optedIn).orElse(false);

        NotificationOutboxEntry entry = new NotificationOutboxEntry(
                "ntf_" + UUID.randomUUID().toString().replace("-", ""),
                request.organizationId(),
                request.recipientSubjectId().trim(),
                request.channel(),
                request.eventType(),
                idempotencyKey,
                locale,
                template,
                redacted,
                optedIn ? NotificationDeliveryStatus.QUEUED : NotificationDeliveryStatus.SKIPPED_OPT_OUT,
                0,
                optedIn ? null : "recipient opted out or missing consent",
                now,
                now
        );
        outbox.saveNew(entry);

        if (!optedIn) {
            return entry;
        }

        // Paid providers remain disabled — only local sandbox capture.
        if (PAID_PROVIDER_MODE != PaidMessagingProviderMode.DISABLED) {
            throw new IllegalStateException("paid providers must stay DISABLED in this foundation");
        }
        try {
            deliveryAdapter.deliver(entry);
            NotificationOutboxEntry sent = entry.withStatus(
                    NotificationDeliveryStatus.SENT_LOCAL, 1, null, clock.instant()
            );
            outbox.update(sent);
            return sent;
        } catch (RuntimeException error) {
            NotificationOutboxEntry failed = entry.withStatus(
                    NotificationDeliveryStatus.FAILED, 1, error.getMessage(), clock.instant()
            );
            outbox.update(failed);
            return failed;
        }
    }

    static String redactPayload(Map<String, String> payload) {
        if (payload == null || payload.isEmpty()) {
            return "{}";
        }
        Map<String, String> safe = new LinkedHashMap<>();
        for (Map.Entry<String, String> entry : payload.entrySet()) {
            if (entry.getKey() == null) {
                continue;
            }
            String key = entry.getKey().trim();
            if (BLOCKED_PAYLOAD_KEYS.stream().anyMatch(blocked -> blocked.equalsIgnoreCase(key))) {
                safe.put(key, "[REDACTED]");
            } else {
                safe.put(key, entry.getValue() == null ? "" : entry.getValue());
            }
        }
        return safe.toString();
    }

    private static void requireNonBlank(String value, String name) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(name + " is required");
        }
    }
}
