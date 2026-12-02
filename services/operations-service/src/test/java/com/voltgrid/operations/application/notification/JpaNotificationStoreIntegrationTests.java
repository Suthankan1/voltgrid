package com.voltgrid.operations.application.notification;

import com.voltgrid.operations.PostgresTestConfiguration;
import com.voltgrid.operations.domain.notification.NotificationChannel;
import com.voltgrid.operations.domain.notification.NotificationDeliveryStatus;
import com.voltgrid.operations.domain.notification.NotificationEventType;
import com.voltgrid.operations.domain.notification.NotificationOutboxEntry;
import com.voltgrid.operations.domain.notification.NotificationPreference;
import com.voltgrid.operations.domain.notification.PaidMessagingProviderMode;
import com.voltgrid.operations.infrastructure.persistence.notification.JpaNotificationOutboxStore;
import com.voltgrid.operations.infrastructure.persistence.notification.JpaNotificationPreferenceStore;
import com.voltgrid.operations.infrastructure.persistence.notification.NotificationOutboxJpaRepository;
import com.voltgrid.operations.infrastructure.persistence.notification.NotificationPreferenceJpaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(
        properties = {
                "spring.kafka.listener.auto-startup=false",
                "voltgrid.security.require-auth=false"
        }
)
@Import(PostgresTestConfiguration.class)
@ActiveProfiles("notification-sandbox")
class JpaNotificationStoreIntegrationTests {

    private static final Instant NOW = Instant.parse("2026-12-01T13:30:00Z");

    @Autowired
    private JpaNotificationPreferenceStore preferenceStore;

    @Autowired
    private JpaNotificationOutboxStore outboxStore;

    @Autowired
    private NotificationPreferenceJpaRepository preferenceRepository;

    @Autowired
    private NotificationOutboxJpaRepository outboxRepository;

    @Autowired
    private LocalCaptureNotificationAdapter deliveryAdapter;

    @BeforeEach
    void clean() {
        outboxRepository.deleteAll();
        preferenceRepository.deleteAll();
        deliveryAdapter.clearCaptured();
    }

    @Test
    void productionBeansAreJpaNotInMemory() {
        assertThat(preferenceStore).isInstanceOf(JpaNotificationPreferenceStore.class);
        assertThat(outboxStore).isInstanceOf(JpaNotificationOutboxStore.class);
        assertThat(preferenceStore).isNotInstanceOf(InMemoryNotificationPreferenceStore.class);
        assertThat(outboxStore).isNotInstanceOf(InMemoryNotificationOutboxStore.class);
    }

    @Test
    void disabledDeliveryPersistsWithoutAnAttemptAndReplaysTheSameEntry() {
        var service = new NotificationDispatchService(preferenceStore, outboxStore, null, Clock.fixed(NOW, ZoneOffset.UTC));
        service.upsertPreference(new NotificationPreference(
                "pref-disabled", "org-n", "driver-1", NotificationChannel.EMAIL,
                NotificationEventType.SUPPORT_UPDATE, true, "en", NOW
        ));
        var request = new NotificationDispatchRequest("org-n", "driver-1", NotificationChannel.EMAIL,
                NotificationEventType.SUPPORT_UPDATE, "en", null, Map.of(), "evt-disabled");

        var entry = service.dispatch(request);
        assertThat(entry.status()).isEqualTo(NotificationDeliveryStatus.SKIPPED_DISABLED);
        assertThat(entry.attemptCount()).isZero();
        assertThat(entry.lastError()).isEqualTo("notification delivery is disabled");
        assertThat(service.dispatch(request)).isEqualTo(entry);
        assertThat(deliveryAdapter.captured()).isEmpty();
    }

    @Test
    void preferenceUpsertAndLocalDispatchPersist() {
        NotificationDispatchService service = new NotificationDispatchService(
                preferenceStore,
                outboxStore,
                deliveryAdapter,
                Clock.fixed(NOW, ZoneOffset.UTC)
        );
        assertThat(service.paidProviderMode()).isEqualTo(PaidMessagingProviderMode.DISABLED);

        service.upsertPreference(new NotificationPreference(
                "pref-persist",
                "org-n",
                "driver-1",
                NotificationChannel.EMAIL,
                NotificationEventType.SUPPORT_UPDATE,
                true,
                "en",
                NOW
        ));

        NotificationPreference reloaded = preferenceStore.find(
                "org-n", "driver-1", NotificationChannel.EMAIL, NotificationEventType.SUPPORT_UPDATE
        ).orElseThrow();
        assertThat(reloaded.optedIn()).isTrue();
        assertThat(reloaded.id()).isEqualTo("pref-persist");

        Instant later = Instant.parse("2026-12-01T13:31:00Z");
        service.upsertPreference(new NotificationPreference(
                "pref-ignored-new-id",
                "org-n",
                "driver-1",
                NotificationChannel.EMAIL,
                NotificationEventType.SUPPORT_UPDATE,
                false,
                "si",
                later
        ));
        NotificationPreference updated = preferenceStore.find(
                "org-n", "driver-1", NotificationChannel.EMAIL, NotificationEventType.SUPPORT_UPDATE
        ).orElseThrow();
        assertThat(updated.id()).isEqualTo("pref-persist");
        assertThat(updated.optedIn()).isFalse();
        assertThat(updated.locale()).isEqualTo("si");

        // Re-enable and dispatch
        service.upsertPreference(new NotificationPreference(
                "pref-persist",
                "org-n",
                "driver-1",
                NotificationChannel.EMAIL,
                NotificationEventType.SUPPORT_UPDATE,
                true,
                "en",
                later
        ));

        NotificationOutboxEntry sent = service.dispatch(new NotificationDispatchRequest(
                "org-n",
                "driver-1",
                NotificationChannel.EMAIL,
                NotificationEventType.SUPPORT_UPDATE,
                "en",
                "notify.support",
                Map.of("reference", "VG-T-9", "token", "secret"),
                "evt-persist-1"
        ));
        assertThat(sent.status()).isEqualTo(NotificationDeliveryStatus.SENT_LOCAL);
        assertThat(sent.payloadRedacted()).contains("[REDACTED]").contains("VG-T-9");

        NotificationOutboxEntry fromDb = outboxStore.findByIdempotencyKey(
                "org-n",
                "SUPPORT_UPDATE|driver-1|EMAIL|evt-persist-1"
        ).orElseThrow();
        assertThat(fromDb.id()).isEqualTo(sent.id());
        assertThat(fromDb.status()).isEqualTo(NotificationDeliveryStatus.SENT_LOCAL);
        assertThat(fromDb.attemptCount()).isEqualTo(1);

        NotificationOutboxEntry replay = service.dispatch(new NotificationDispatchRequest(
                "org-n",
                "driver-1",
                NotificationChannel.EMAIL,
                NotificationEventType.SUPPORT_UPDATE,
                "en",
                "notify.support",
                Map.of("reference", "VG-T-9"),
                "evt-persist-1"
        ));
        assertThat(replay.id()).isEqualTo(sent.id());
        assertThat(outboxStore.listByOrganization("org-n")).hasSize(1);
        assertThat(deliveryAdapter.captured()).hasSize(1);
    }
}
