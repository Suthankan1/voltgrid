package com.voltgrid.station.messaging.outbox;

import com.voltgrid.station.StationServiceApplication;
import com.voltgrid.station.application.StationQueryService;
import com.voltgrid.station.domain.StationStatus;
import org.apache.kafka.clients.admin.AdminClient;
import org.apache.kafka.clients.admin.AdminClientConfig;
import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.kafka.KafkaContainer;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.net.ServerSocket;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Application-level restore + replay boot drill (VG-205).
 *
 * <p>Simulates a restored PostgreSQL snapshot that already contains a station row and an
 * unpublished outbox event, then boots Station Service with the scheduled relay enabled and
 * asserts the restored unpublished event is published to Kafka.
 */
@Testcontainers
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class OutboxRestoreReplayBootIntegrationTests {

    private static final String TOPIC = "voltgrid.station-status-changed.v1";
    private static final String STATION_ID = "STATION-RESTORE-BOOT";
    private static final UUID EVENT_ID = UUID.fromString("00000000-0000-4000-8000-000000000301");

    @Container
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:18.6")
            .withDatabaseName("voltgrid_station")
            .withUsername("voltgrid")
            .withPassword("voltgrid_dev");

    @Container
    static final KafkaContainer KAFKA = new KafkaContainer("apache/kafka:4.2.1");

    private ConfigurableApplicationContext seedContext;
    private ConfigurableApplicationContext replayContext;

    @BeforeAll
    void createTopic() throws Exception {
        try (var admin = AdminClient.create(Map.of(
                AdminClientConfig.BOOTSTRAP_SERVERS_CONFIG, KAFKA.getBootstrapServers()))) {
            admin.createTopics(List.of(new NewTopic(TOPIC, 1, (short) 1))).all().get();
        }
    }

    @AfterEach
    void stopContexts() {
        closeQuietly(replayContext);
        replayContext = null;
        closeQuietly(seedContext);
        seedContext = null;
    }

    @Test
    void restoredUnpublishedOutboxIsPublishedOnScheduledBoot() throws Exception {
        // Phase 1: migrate schema and materialize a "restored" snapshot (relay off).
        seedContext = startContext("station-restore-seed", false);
        JdbcTemplate jdbc = seedContext.getBean(JdbcTemplate.class);
        jdbc.update(
                """
                INSERT INTO charging_stations (id, name, status, organization_id)
                VALUES (?, ?, ?, ?)
                ON CONFLICT (id) DO UPDATE SET name = EXCLUDED.name, status = EXCLUDED.status
                """,
                STATION_ID,
                "Restore Boot Fixture",
                StationStatus.ONLINE.name(),
                "org_voltgrid_default"
        );

        OutboxEventRepository seedRepository = seedContext.getBean(OutboxEventRepository.class);
        seedRepository.deleteAll();
        Instant restoredAt = Instant.parse("2026-12-01T08:00:00Z");
        seedRepository.saveAndFlush(new OutboxEventEntity(
                EVENT_ID,
                "ChargingStation",
                STATION_ID,
                "StationStatusChanged",
                """
                {"eventId":"%s","stationId":"%s","previousStatus":"OFFLINE","currentStatus":"ONLINE","organizationId":"org_voltgrid_default"}
                """.formatted(EVENT_ID, STATION_ID),
                restoredAt,
                restoredAt
        ));
        assertThat(seedRepository.findById(EVENT_ID).orElseThrow().getPublishedAt()).isNull();
        closeQuietly(seedContext);
        seedContext = null;

        // Phase 2: boot against the restored database with scheduled relay enabled.
        replayContext = startContext("station-restore-replay", true);
        OutboxEventRepository replayRepository = replayContext.getBean(OutboxEventRepository.class);

        assertThat(replayContext.getBean(StationQueryService.class)
                .findByIdAndOrganizationId(STATION_ID, "org_voltgrid_default"))
                .isPresent()
                .get()
                .extracting(station -> station.id(), station -> station.status())
                .containsExactly(STATION_ID, StationStatus.ONLINE);

        awaitCondition(
                Duration.ofSeconds(45),
                () -> replayRepository.findById(EVENT_ID)
                        .map(event -> event.getPublishedAt() != null)
                        .orElse(false),
                "restored unpublished outbox was not published after scheduled boot"
        );

        List<ConsumerRecord<String, String>> records = consumePublishedRecords(1);
        assertThat(records).hasSize(1);
        assertThat(records.getFirst().key()).isEqualTo(STATION_ID);
        assertThat(records.getFirst().value()).contains(EVENT_ID.toString());
        assertThat(replayRepository.findById(EVENT_ID).orElseThrow().getPublishedAt()).isNotNull();
    }

    private ConfigurableApplicationContext startContext(String applicationName, boolean relayEnabled)
            throws Exception {
        return new SpringApplicationBuilder(StationServiceApplication.class)
                .run(
                        "--spring.application.name=" + applicationName,
                        "--server.port=" + freePort(),
                        "--spring.datasource.url=" + POSTGRES.getJdbcUrl(),
                        "--spring.datasource.username=" + POSTGRES.getUsername(),
                        "--spring.datasource.password=" + POSTGRES.getPassword(),
                        "--spring.kafka.bootstrap-servers=" + KAFKA.getBootstrapServers(),
                        "--voltgrid.kafka.outbox.relay-enabled=" + relayEnabled,
                        "--voltgrid.kafka.outbox.poll-delay-ms=50",
                        "--voltgrid.kafka.outbox.max-events-per-poll=5",
                        "--voltgrid.data-retention.enabled=false",
                        "--voltgrid.station.command-dispatch.recovery-enabled=false",
                        "--voltgrid.station.command-timeout.enabled=false",
                        "--voltgrid.security.require-auth=false",
                        "--voltgrid.ocpp.auth-required=false",
                        "--voltgrid.ocpp.require-secure-transport=false",
                        "--spring.grpc.client.channel.authorization.ssl.enabled=false",
                        "--management.otlp.metrics.export.enabled=false",
                        "--management.endpoints.web.exposure.include=health"
                );
    }

    private List<ConsumerRecord<String, String>> consumePublishedRecords(int expected)
            throws Exception {
        Map<String, Object> consumerProps = new HashMap<>();
        consumerProps.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, KAFKA.getBootstrapServers());
        consumerProps.put(ConsumerConfig.GROUP_ID_CONFIG, "restore-replay-boot-" + UUID.randomUUID());
        consumerProps.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");
        consumerProps.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class.getName());
        consumerProps.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class.getName());

        List<ConsumerRecord<String, String>> records = new ArrayList<>();
        try (KafkaConsumer<String, String> consumer = new KafkaConsumer<>(consumerProps)) {
            consumer.subscribe(List.of(TOPIC));
            Instant deadline = Instant.now().plusSeconds(30);
            while (records.size() < expected && Instant.now().isBefore(deadline)) {
                consumer.poll(Duration.ofMillis(500)).forEach(records::add);
            }
        }
        return records;
    }

    private static void awaitCondition(Duration timeout, Condition condition, String failureMessage)
            throws InterruptedException {
        Instant deadline = Instant.now().plus(timeout);
        AssertionError lastFailure = null;
        while (Instant.now().isBefore(deadline)) {
            try {
                if (condition.matches()) {
                    return;
                }
            } catch (AssertionError failure) {
                lastFailure = failure;
            }
            Thread.sleep(100);
        }
        if (lastFailure != null) {
            throw lastFailure;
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

    private static void closeQuietly(ConfigurableApplicationContext context) {
        if (context != null && context.isActive()) {
            context.close();
        }
    }
}
