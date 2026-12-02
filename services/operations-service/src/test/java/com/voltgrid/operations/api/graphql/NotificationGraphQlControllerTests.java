package com.voltgrid.operations.api.graphql;

import com.voltgrid.operations.api.security.SecurityContext;
import com.voltgrid.operations.application.notification.NotificationDispatchRequest;
import com.voltgrid.operations.application.notification.NotificationDispatchService;
import com.voltgrid.operations.application.notification.NotificationOutboxStore;
import com.voltgrid.operations.application.security.DeniedAuditClient;
import com.voltgrid.operations.domain.notification.NotificationChannel;
import com.voltgrid.operations.domain.notification.NotificationDeliveryStatus;
import com.voltgrid.operations.domain.notification.NotificationEventType;
import com.voltgrid.operations.domain.notification.NotificationOutboxEntry;
import com.voltgrid.operations.domain.notification.NotificationPreference;
import com.voltgrid.operations.domain.security.AuthenticatedUser;
import com.voltgrid.operations.domain.security.OrganizationRole;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.graphql.test.autoconfigure.GraphQlTest;
import org.springframework.context.annotation.Import;
import org.springframework.graphql.test.tester.GraphQlTester;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@GraphQlTest(NotificationGraphQlController.class)
@Import(OperationsGraphQlExceptionHandler.class)
class NotificationGraphQlControllerTests {

    private static final Instant NOW = Instant.parse("2026-12-01T12:00:00Z");

    @Autowired
    private GraphQlTester graphQlTester;

    @MockitoBean
    private NotificationDispatchService dispatchService;

    @MockitoBean
    private NotificationOutboxStore outboxStore;

    @MockitoBean
    private DeniedAuditClient deniedAuditClient;

    @MockitoBean
    private Clock clock;

    @BeforeEach
    void setUp() {
        SecurityContext.set(new AuthenticatedUser("op-1", "op@voltgrid.lk", OrganizationRole.ORG_ADMIN, "org-a"));
        when(clock.instant()).thenReturn(NOW);
        when(clock.getZone()).thenReturn(ZoneOffset.UTC);
    }

    @AfterEach
    void tearDown() {
        SecurityContext.clear();
    }

    @Test
    void shouldReportPaidProvidersDisabled() {
        graphQlTester.document("""
                query {
                  notificationProviderStatus {
                    paidProviderMode
                    paidProviderEnabled
                    remoteDeliveryClaimAllowed
                  }
                }
                """)
                .execute()
                .path("notificationProviderStatus.paidProviderMode").entity(String.class).isEqualTo("DISABLED")
                .path("notificationProviderStatus.paidProviderEnabled").entity(Boolean.class).isEqualTo(false)
                .path("notificationProviderStatus.remoteDeliveryClaimAllowed").entity(Boolean.class).isEqualTo(false);
    }

    @Test
    void shouldListOutboxWithoutRemoteDeliveryClaim() {
        when(outboxStore.listByOrganization("org-a")).thenReturn(List.of(sampleOutbox()));

        graphQlTester.document("""
                query {
                  notificationOutbox {
                    id
                    status
                    remoteDeliveryClaimed
                    paidProviderMode
                  }
                }
                """)
                .execute()
                .path("notificationOutbox[0].status").entity(String.class).isEqualTo("SENT_LOCAL")
                .path("notificationOutbox[0].remoteDeliveryClaimed").entity(Boolean.class).isEqualTo(false)
                .path("notificationOutbox[0].paidProviderMode").entity(String.class).isEqualTo("DISABLED");
    }

    @Test
    void shouldUpsertPreference() {
        when(dispatchService.upsertPreference(any(NotificationPreference.class))).thenAnswer(inv -> inv.getArgument(0));

        graphQlTester.document("""
                mutation {
                  upsertNotificationPreference(input: {
                    recipientSubjectId: "drv-1"
                    channel: EMAIL
                    eventType: CHARGING_COMPLETED
                    optedIn: true
                    locale: "en"
                  }) {
                    recipientSubjectId
                    channel
                    optedIn
                  }
                }
                """)
                .execute()
                .path("upsertNotificationPreference.recipientSubjectId").entity(String.class).isEqualTo("drv-1")
                .path("upsertNotificationPreference.optedIn").entity(Boolean.class).isEqualTo(true);

        verify(dispatchService).upsertPreference(any(NotificationPreference.class));
    }

    @Test
    void shouldDispatchLocalOnly() {
        when(dispatchService.dispatch(any(NotificationDispatchRequest.class))).thenReturn(sampleOutbox());

        graphQlTester.document("""
                mutation {
                  dispatchNotification(input: {
                    recipientSubjectId: "drv-1"
                    channel: EMAIL
                    eventType: CHARGING_COMPLETED
                    eventId: "evt-1"
                    payloadEntries: ["message=done", "token=secret"]
                  }) {
                    status
                    remoteDeliveryClaimed
                    paidProviderMode
                  }
                }
                """)
                .execute()
                .path("dispatchNotification.status").entity(String.class).isEqualTo("SENT_LOCAL")
                .path("dispatchNotification.remoteDeliveryClaimed").entity(Boolean.class).isEqualTo(false);

        verify(dispatchService).dispatch(any(NotificationDispatchRequest.class));
    }

    private static NotificationOutboxEntry sampleOutbox() {
        return new NotificationOutboxEntry(
                "ntf_1",
                "org-a",
                "drv-1",
                NotificationChannel.EMAIL,
                NotificationEventType.CHARGING_COMPLETED,
                "CHARGING_COMPLETED|drv-1|EMAIL|evt-1",
                "en",
                "notify.charging_completed",
                "{message=done, token=[REDACTED]}",
                NotificationDeliveryStatus.SENT_LOCAL,
                1,
                null,
                NOW,
                NOW
        );
    }
}
