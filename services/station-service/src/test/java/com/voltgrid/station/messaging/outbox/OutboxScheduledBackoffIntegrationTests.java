package com.voltgrid.station.messaging.outbox;

import com.voltgrid.station.StationServiceApplication;
import org.apache.kafka.clients.admin.AdminClient;
import org.apache.kafka.clients.admin.AdminClientConfig;
import org.apache.kafka.clients.admin.NewTopic;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.kafka.KafkaContainer;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.net.ServerSocket;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Natural {@link OutboxRelayScheduler} backoff: live broker pause causes the
 * scheduled relay to record failure/retry state and skip the row until the
 * backoff window elapses (or operator clears it).
 */
@Testcontainers
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class OutboxScheduledBackoffIntegrationTests {

    private static final String TOPIC = "voltgrid.station-status-changed.v1";

    @Container
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:18.6")
            .withDatabaseName("voltgrid_station")
            .withUsername("voltgrid")
            .withPassword("voltgrid_dev");

    @Container
    static final KafkaContainer KAFKA = new KafkaContainer("apache/kafka:4.2.1");

    private ConfigurableApplicationContext context;

    @BeforeAll
    void startScheduledRelay() throws Exception {
        try (var admin = AdminClient.create(Map.of(
                AdminClientConfig.BOOTSTRAP_SERVERS_CONFIG, KAFKA.getBootstrapServers()))) {
            admin.createTopics(List.of(new NewTopic(TOPIC, 1, (short) 1))).all().get();
        }

        context = new SpringApplicationBuilder(StationServiceApplication.class)
                .run(
                        "--spring.application.name=station-scheduled-backoff",
                        "--server.port=" + freePort(),
                        "--spring.datasource.url=" + POSTGRES.getJdbcUrl(),
                        "--spring.datasource.username=" + POSTGRES.getUsername(),
                        "--spring.datasource.password=" + POSTGRES.getPassword(),
                        "--spring.kafka.bootstrap-servers=" + KAFKA.getBootstrapServers(),
                        "--voltgrid.kafka.outbox.relay-enabled=true",
                        "--voltgrid.kafka.outbox.poll-delay-ms=50",
                        "--voltgrid.kafka.outbox.max-events-per-poll=5",
                        "--voltgrid.kafka.outbox.publish-timeout=1s",
                        "--spring.kafka.producer.properties.max.block.ms=1000",
                        "--spring.kafka.producer.properties.request.timeout.ms=1000",
                        "--spring.kafka.producer.properties.delivery.timeout.ms=2000",
                        "--voltgrid.station.command-dispatch.recovery-enabled=false",
                        "--voltgrid.station.command-timeout.enabled=false",
                        "--voltgrid.security.require-auth=false",
                        "--voltgrid.ocpp.auth-required=false",
                        "--voltgrid.ocpp.require-secure-transport=false",
                        "--spring.grpc.client.channel.authorization.ssl.enabled=false",
                        "--management.otlp.metrics.export.enabled=false",
                        "--management.endpoints.web.exposure.include=health"
                );

        assertThat(context.getBean(OutboxRelayScheduler.class)).isNotNull();
    }

    @AfterAll
    void stopScheduledRelay() {
        if (context != null && context.isActive()) {
            context.close();
        }
    }

    @BeforeEach
    void cleanOutbox() {
        context.getBean(OutboxEventRepository.class).deleteAll();
    }

    @Test
    void scheduledRelayRecordsFailureAndHonorsBackoffWhileBrokerPaused() throws Exception {
        UUID eventId = UUID.fromString("00000000-0000-4000-8000-000000000211");
        OutboxEventRepository repository = context.getBean(OutboxEventRepository.class);

        // Pause before inserting so the scheduler cannot win a race and publish successfully.
        KAFKA.getDockerClient().pauseContainerCmd(KAFKA.getContainerId()).exec();
        try {
            repository.saveAndFlush(new OutboxEventEntity(
                    eventId,
                    "ChargingStation",
                    "STATION-SCHED-BACKOFF",
                    "StationStatusChanged",
                    """
                    {"eventId":"%s","stationId":"STATION-SCHED-BACKOFF","previousStatus":"OFFLINE","currentStatus":"ONLINE"}
                    """.formatted(eventId),
                    Instant.parse("2026-12-01T13:30:00Z"),
                    Instant.parse("2026-12-01T13:30:00Z")
            ));

            // Producer may block on max.block.ms before Future.get(publish-timeout); keep headroom.
            awaitCondition(
                    Duration.ofSeconds(60),
                    () -> {
                        OutboxEventEntity event = repository.findById(eventId).orElseThrow();
                        return event.getPublishedAt() == null
                                && event.getRetryCount() >= 1
                                && event.getLastError() != null
                                && !event.getLastError().isBlank();
                    },
                    "scheduled relay did not record a publish failure during broker pause"
            );

            OutboxEventEntity failed = repository.findById(eventId).orElseThrow();
            int retryCount = failed.getRetryCount();
            Instant attemptedAt = failed.getLastAttemptedAt();
            assertThat(attemptedAt).isNotNull();

            Thread.sleep(200L);

            OutboxEventEntity stillBackingOff = repository.findById(eventId).orElseThrow();
            assertThat(stillBackingOff.getPublishedAt()).isNull();
            assertThat(stillBackingOff.getRetryCount()).isEqualTo(retryCount);
            assertThat(stillBackingOff.getLastAttemptedAt()).isEqualTo(attemptedAt);
        } finally {
            KAFKA.getDockerClient().unpauseContainerCmd(KAFKA.getContainerId()).exec();
        }

        // Operator-equivalent clear of backoff after broker health returns.
        var jdbc = context.getBean(org.springframework.jdbc.core.JdbcTemplate.class);
        jdbc.update("""
                UPDATE outbox_events
                SET retry_count = 0, last_attempted_at = NULL, last_error = NULL
                WHERE id = ?
                """, eventId);

        awaitCondition(
                Duration.ofSeconds(45),
                () -> repository.findById(eventId).orElseThrow().getPublishedAt() != null,
                "scheduled relay did not publish after broker recovery and backoff clear"
        );
    }

    private static void awaitCondition(
            Duration timeout,
            Condition condition,
            String failureMessage
    ) throws InterruptedException {
        long deadline = System.nanoTime() + timeout.toNanos();
        while (System.nanoTime() < deadline) {
            if (condition.matches()) {
                return;
            }
            Thread.sleep(50L);
        }
        throw new AssertionError(failureMessage);
    }

    @FunctionalInterface
    private interface Condition {
        boolean matches();
    }

    private static int freePort() throws Exception {
        try (ServerSocket socket = new ServerSocket(0)) {
            return socket.getLocalPort();
        }
    }
}
