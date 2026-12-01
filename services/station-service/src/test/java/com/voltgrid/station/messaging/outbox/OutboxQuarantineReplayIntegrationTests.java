package com.voltgrid.station.messaging.outbox;

import com.voltgrid.station.api.security.SecurityContext;
import com.voltgrid.station.application.security.TenantAccessDeniedException;
import com.voltgrid.station.domain.security.AuthenticatedUser;
import com.voltgrid.station.domain.security.Role;
import com.voltgrid.station.support.PostgresTestConfiguration;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Instant;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest(properties = {
        "voltgrid.kafka.outbox.relay-enabled=false",
        "voltgrid.station.command-dispatch.recovery-enabled=false",
        "voltgrid.station.command-timeout.enabled=false",
        "voltgrid.security.require-auth=false"
})
@Import(PostgresTestConfiguration.class)
class OutboxQuarantineReplayIntegrationTests {

    @Autowired
    private OutboxEventRepository outboxEventRepository;

    @Autowired
    private OutboxQuarantineReplayService replayService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @BeforeEach
    void clean() {
        SecurityContext.clear();
        outboxEventRepository.deleteAll();
        // administrative_audit_events is append-only (V17 trigger); do not DELETE/TRUNCATE.
        // Assertions scope by resource_id of the fixture event.
    }

    @AfterEach
    void clearSecurity() {
        SecurityContext.clear();
    }

    @Test
    void quarantinedStatePersistsAndBlocksClaimsUntilOperatorReplay() {
        UUID eventId = UUID.fromString("00000000-0000-4000-8000-000000000201");
        OutboxEventEntity event = new OutboxEventEntity(
                eventId,
                "ChargingStation",
                "STATION-Q-PERSIST",
                "StationStatusChanged",
                "{\"stationId\":\"STATION-Q-PERSIST\"}",
                Instant.parse("2026-12-01T13:00:00Z"),
                Instant.parse("2026-12-01T13:00:00Z")
        );
        for (int attempt = 0; attempt < 5; attempt++) {
            event.recordFailure("poison", Instant.parse("2026-12-01T13:01:00Z"));
        }
        outboxEventRepository.saveAndFlush(event);

        outboxEventRepository.findById(eventId).orElseThrow();
        assertThat(outboxEventRepository.countByPublishedAtIsNullAndRetryCountGreaterThanEqual(5))
                .isEqualTo(1);

        var claimed = new TransactionTemplate(transactionManager).execute(
                status -> outboxEventRepository.findNextUnpublishedForUpdate()
        );
        assertThat(claimed).isEmpty();

        Map<String, Object> row = jdbcTemplate.queryForMap(
                """
                SELECT retry_count, last_error, published_at
                FROM outbox_events WHERE id = ?
                """,
                eventId
        );
        assertThat(((Number) row.get("retry_count")).intValue()).isEqualTo(5);
        assertThat(row.get("published_at")).isNull();
        assertThat(row.get("last_error")).isEqualTo("poison");
    }

    @Test
    void platformAdminSingleEventReplayClearsQuarantineAndWritesAudit() {
        UUID eventId = UUID.fromString("00000000-0000-4000-8000-000000000202");
        OutboxEventEntity event = new OutboxEventEntity(
                eventId,
                "ChargingStation",
                "STATION-Q-REPLAY",
                "StationStatusChanged",
                "{\"stationId\":\"STATION-Q-REPLAY\"}",
                Instant.parse("2026-12-01T13:10:00Z"),
                Instant.parse("2026-12-01T13:10:00Z")
        );
        for (int attempt = 0; attempt < 5; attempt++) {
            event.recordFailure("poison", Instant.parse("2026-12-01T13:11:00Z"));
        }
        outboxEventRepository.saveAndFlush(event);

        SecurityContext.set(new AuthenticatedUser(
                "platform-admin-01",
                "admin@voltgrid.test",
                Set.of(Role.PLATFORM_ADMIN.name()),
                "org_voltgrid_default"
        ));

        assertThat(replayService.requeueQuarantinedEvent(eventId)).isTrue();

        OutboxEventEntity reloaded = outboxEventRepository.findById(eventId).orElseThrow();
        assertThat(reloaded.getRetryCount()).isZero();
        assertThat(reloaded.getLastError()).isNull();
        assertThat(reloaded.getLastAttemptedAt()).isNull();

        var claimed = new TransactionTemplate(transactionManager).execute(
                status -> outboxEventRepository.findNextUnpublishedForUpdate().orElseThrow()
        );
        assertThat(claimed.getId()).isEqualTo(eventId);

        Map<String, Object> audit = jdbcTemplate.queryForMap(
                """
                SELECT event_type, outcome, action, resource_type, resource_id, actor_id
                FROM administrative_audit_events
                WHERE resource_id = ?
                """,
                eventId.toString()
        );
        assertThat(audit.get("event_type")).isEqualTo("OUTBOX_EVENT_REQUEUED");
        assertThat(audit.get("outcome")).isEqualTo("SUCCESS");
        assertThat(audit.get("action")).isEqualTo("REQUEUE");
        assertThat(audit.get("resource_type")).isEqualTo("OUTBOX_EVENT");
        assertThat(audit.get("actor_id")).isEqualTo("platform-admin-01");
    }

    @Test
    void nonAdminReplayIsDeniedAndAuditedWithoutClearingQuarantine() {
        UUID eventId = UUID.fromString("00000000-0000-4000-8000-000000000203");
        OutboxEventEntity event = new OutboxEventEntity(
                eventId,
                "ChargingStation",
                "STATION-Q-DENY",
                "StationStatusChanged",
                "{\"stationId\":\"STATION-Q-DENY\"}",
                Instant.parse("2026-12-01T13:20:00Z"),
                Instant.parse("2026-12-01T13:20:00Z")
        );
        for (int attempt = 0; attempt < 5; attempt++) {
            event.recordFailure("poison", Instant.parse("2026-12-01T13:21:00Z"));
        }
        outboxEventRepository.saveAndFlush(event);

        SecurityContext.set(new AuthenticatedUser(
                "operator-01",
                "operator@voltgrid.test",
                Set.of(Role.OPERATOR.name()),
                "org_voltgrid_default"
        ));

        assertThatThrownBy(() -> replayService.requeueQuarantinedEvent(eventId))
                .isInstanceOf(TenantAccessDeniedException.class)
                .hasMessageContaining("Platform administration permission required");

        assertThat(outboxEventRepository.findById(eventId).orElseThrow().getRetryCount()).isEqualTo(5);

        Map<String, Object> audit = jdbcTemplate.queryForMap(
                """
                SELECT event_type, outcome, actor_id
                FROM administrative_audit_events
                WHERE resource_id = ?
                """,
                eventId.toString()
        );
        assertThat(audit.get("event_type")).isEqualTo("OUTBOX_REQUEUE_DENIED");
        assertThat(audit.get("outcome")).isEqualTo("DENIED");
        assertThat(audit.get("actor_id")).isEqualTo("operator-01");
    }
}
