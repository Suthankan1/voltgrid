package com.voltgrid.operations.application.notification;

import com.voltgrid.operations.domain.notification.NotificationChannel;
import com.voltgrid.operations.domain.notification.NotificationDeliveryStatus;
import com.voltgrid.operations.domain.notification.NotificationEventType;
import com.voltgrid.operations.domain.notification.NotificationOutboxEntry;
import com.voltgrid.operations.domain.notification.NotificationPreference;
import com.voltgrid.operations.domain.notification.PaidMessagingProviderMode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class NotificationDispatchServiceTests {

    private static final Instant NOW = Instant.parse("2026-12-01T07:00:00Z");

    private InMemoryNotificationPreferenceStore preferences;
    private InMemoryNotificationOutboxStore outbox;
    private LocalCaptureNotificationAdapter adapter;
    private NotificationDispatchService service;

    @BeforeEach
    void setUp() {
        preferences = new InMemoryNotificationPreferenceStore();
        outbox = new InMemoryNotificationOutboxStore();
        adapter = new LocalCaptureNotificationAdapter();
        service = new NotificationDispatchService(
                preferences, outbox, adapter, Clock.fixed(NOW, ZoneOffset.UTC)
        );
    }

    @Test
    void paidProvidersRemainDisabled() {
        assertThat(service.paidProviderMode()).isEqualTo(PaidMessagingProviderMode.DISABLED);
    }

    @Test
    void skipsWhenNotOptedIn() {
        NotificationOutboxEntry entry = service.dispatch(request("evt-1"));
        assertThat(entry.status()).isEqualTo(NotificationDeliveryStatus.SKIPPED_OPT_OUT);
        assertThat(adapter.captured()).isEmpty();
    }

    @Test
    void dispatchesLocalCaptureWhenOptedInAndRedactsSecrets() {
        service.upsertPreference(new NotificationPreference(
                "pref-1", "org-1", "driver-1", NotificationChannel.EMAIL,
                NotificationEventType.SUPPORT_UPDATE, true, "en", NOW
        ));

        NotificationOutboxEntry entry = service.dispatch(new NotificationDispatchRequest(
                "org-1",
                "driver-1",
                NotificationChannel.EMAIL,
                NotificationEventType.SUPPORT_UPDATE,
                "en",
                "notify.support",
                Map.of("reference", "VG-T-1", "token", "secret-token", "stationId", "STATION-1"),
                "evt-2"
        ));

        assertThat(entry.status()).isEqualTo(NotificationDeliveryStatus.SENT_LOCAL);
        assertThat(entry.payloadRedacted()).contains("[REDACTED]").contains("VG-T-1");
        assertThat(adapter.captured()).hasSize(1);
    }

    @Test
    void idempotentReplayDoesNotDuplicateCapture() {
        service.upsertPreference(new NotificationPreference(
                "pref-1", "org-1", "driver-1", NotificationChannel.IN_APP,
                NotificationEventType.RECOVERY_UPDATE, true, "en", NOW
        ));
        NotificationOutboxEntry first = service.dispatch(request("evt-dup"));
        NotificationOutboxEntry second = service.dispatch(request("evt-dup"));
        assertThat(second.id()).isEqualTo(first.id());
        assertThat(adapter.captured()).hasSize(1);
    }

    private static NotificationDispatchRequest request(String eventId) {
        return new NotificationDispatchRequest(
                "org-1",
                "driver-1",
                NotificationChannel.IN_APP,
                NotificationEventType.RECOVERY_UPDATE,
                "en",
                null,
                Map.of("message", "ok"),
                eventId
        );
    }
}
