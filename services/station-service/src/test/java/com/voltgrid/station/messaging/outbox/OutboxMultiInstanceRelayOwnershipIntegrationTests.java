package com.voltgrid.station.messaging.outbox;

import com.voltgrid.station.StationServiceApplication;
import org.apache.kafka.clients.admin.AdminClient;
import org.apache.kafka.clients.admin.AdminClientConfig;
import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.kafka.KafkaContainer;
import org.testcontainers.postgresql.PostgreSQLContainer;
import tools.jackson.databind.json.JsonMapper;

import java.net.ServerSocket;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Independent multi-instance Station Service outbox ownership.
 * Two separate Spring application contexts share durable PostgreSQL and Kafka
 * with distinct connection pools — not two threads inside one context.
 */
@Testcontainers
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class OutboxMultiInstanceRelayOwnershipIntegrationTests {

    private static final String TOPIC = "voltgrid.station-status-changed.v1";
    private static final JsonMapper JSON = JsonMapper.builder().build();

    @Container
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:18.6")
            .withDatabaseName("voltgrid_station")
            .withUsername("voltgrid")
            .withPassword("voltgrid_dev");

    @Container
    static final KafkaContainer KAFKA = new KafkaContainer("apache/kafka:4.2.1");

    private ConfigurableApplicationContext instanceA;
    private ConfigurableApplicationContext instanceB;

    @BeforeAll
    void startIndependentInstances() throws Exception {
        try (var admin = AdminClient.create(Map.of(
                AdminClientConfig.BOOTSTRAP_SERVERS_CONFIG, KAFKA.getBootstrapServers()))) {
            admin.createTopics(List.of(new NewTopic(TOPIC, 1, (short) 1))).all().get();
        }

        instanceA = startInstance("station-relay-a", freePort());
        instanceB = startInstance("station-relay-b", freePort());

        assertThat(instanceA).isNotSameAs(instanceB);
        assertThat(instanceA.getBean(OutboxEventRepository.class))
                .isNotSameAs(instanceB.getBean(OutboxEventRepository.class));
        assertThat(instanceA.getBean(OutboxRelayService.class))
                .isNotSameAs(instanceB.getBean(OutboxRelayService.class));
        assertThat(instanceA.getBean(PlatformTransactionManager.class))
                .isNotSameAs(instanceB.getBean(PlatformTransactionManager.class));
    }

    @AfterAll
    void stopIndependentInstances() {
        if (instanceB != null) {
            instanceB.close();
        }
        if (instanceA != null) {
            instanceA.close();
        }
    }

    @BeforeEach
    void clearOutbox() {
        instanceA.getBean(OutboxEventRepository.class).deleteAll();
    }

    @Test
    void peerClaimsDifferentEventWhileOtherInstanceHoldsExclusiveRowLock() throws Exception {
        UUID firstId = UUID.randomUUID();
        UUID secondId = UUID.randomUUID();
        saveVia(instanceA, firstId, "STATION-MI-LOCK-1", Instant.parse("2026-12-01T02:00:00Z"));
        saveVia(instanceA, secondId, "STATION-MI-LOCK-2", Instant.parse("2026-12-01T02:00:01Z"));

        CountDownLatch firstClaimed = new CountDownLatch(1);
        CountDownLatch releaseFirst = new CountDownLatch(1);
        var executor = Executors.newFixedThreadPool(2);
        try {
            Future<UUID> held = executor.submit(() -> claimAndHold(instanceA, firstClaimed, releaseFirst));
            assertTrue(firstClaimed.await(10, TimeUnit.SECONDS), "instance A did not claim a row");

            UUID peerClaim = executor.submit(() -> claimNext(instanceB)).get(10, TimeUnit.SECONDS);
            releaseFirst.countDown();
            UUID heldClaim = held.get(10, TimeUnit.SECONDS);

            assertThat(heldClaim).isEqualTo(firstId);
            assertThat(peerClaim).isEqualTo(secondId);
            assertThat(peerClaim).isNotEqualTo(heldClaim);
        } finally {
            releaseFirst.countDown();
            executor.shutdownNow();
            assertTrue(executor.awaitTermination(10, TimeUnit.SECONDS));
        }
    }

    @Test
    void concurrentIndependentRelaysPublishDistinctEventsWithoutSilentLoss() throws Exception {
        UUID firstId = UUID.randomUUID();
        UUID secondId = UUID.randomUUID();
        saveVia(instanceA, firstId, "STATION-MI-PUB-1", Instant.parse("2026-12-01T02:10:00Z"));
        saveVia(instanceA, secondId, "STATION-MI-PUB-2", Instant.parse("2026-12-01T02:10:01Z"));

        CountDownLatch start = new CountDownLatch(1);
        var executor = Executors.newFixedThreadPool(2);
        try {
            Future<Boolean> relayA = executor.submit(() -> {
                assertTrue(start.await(10, TimeUnit.SECONDS));
                return instanceA.getBean(OutboxRelayService.class).relayNext();
            });
            Future<Boolean> relayB = executor.submit(() -> {
                assertTrue(start.await(10, TimeUnit.SECONDS));
                return instanceB.getBean(OutboxRelayService.class).relayNext();
            });
            start.countDown();

            assertThat(relayA.get(30, TimeUnit.SECONDS)).isTrue();
            assertThat(relayB.get(30, TimeUnit.SECONDS)).isTrue();
        } finally {
            start.countDown();
            executor.shutdownNow();
            assertTrue(executor.awaitTermination(10, TimeUnit.SECONDS));
        }

        OutboxEventRepository repository = instanceA.getBean(OutboxEventRepository.class);
        assertThat(repository.findById(firstId).orElseThrow().getPublishedAt()).isNotNull();
        assertThat(repository.findById(secondId).orElseThrow().getPublishedAt()).isNotNull();

        try (var consumer = createConsumer()) {
            consumer.subscribe(List.of(TOPIC));
            var records = awaitDistinctEventRecords(consumer, List.of(firstId, secondId), Duration.ofSeconds(15));
            assertThat(records).extracting(r -> JSON.readTree(r.value()).path("eventId").asText())
                    .containsExactlyInAnyOrder(firstId.toString(), secondId.toString());
            assertThat(records).extracting(ConsumerRecord::key)
                    .containsExactlyInAnyOrder("STATION-MI-PUB-1", "STATION-MI-PUB-2");
        }
    }

    @Test
    void peerRecoversCommittedEventAfterSiblingAckThenDatabaseRollback() {
        UUID eventId = UUID.randomUUID();
        Instant now = Instant.now();
        saveVia(instanceA, eventId, "STATION-MI-RECOVER", now);

        JdbcTemplate jdbc = instanceA.getBean(JdbcTemplate.class);
        jdbc.execute("""
                CREATE OR REPLACE FUNCTION fixture_reject_outbox_publish_mi() RETURNS trigger
                LANGUAGE plpgsql AS $$
                BEGIN
                    RAISE EXCEPTION 'fixture multi-instance outbox commit failure';
                END;
                $$
                """);
        try (var consumer = createConsumer()) {
            jdbc.execute("""
                    CREATE TRIGGER fixture_reject_outbox_publish_mi
                    BEFORE UPDATE OF published_at ON outbox_events
                    FOR EACH ROW WHEN (NEW.published_at IS NOT NULL)
                    EXECUTE FUNCTION fixture_reject_outbox_publish_mi()
                    """);
            try {
                assertThatThrownBy(() -> instanceA.getBean(OutboxRelayService.class).relayNext())
                        .hasStackTraceContaining("fixture multi-instance outbox commit failure");

                OutboxEventEntity retained = instanceB.getBean(OutboxEventRepository.class)
                        .findById(eventId).orElseThrow();
                assertThat(retained.getPublishedAt()).isNull();
                assertThat(retained.getRetryCount()).isZero();
            } finally {
                jdbc.execute("DROP TRIGGER IF EXISTS fixture_reject_outbox_publish_mi ON outbox_events");
            }

            // Peer instance recovers the same durable row (at-least-once).
            assertThat(instanceB.getBean(OutboxRelayService.class).relayNext()).isTrue();
            assertThat(instanceB.getBean(OutboxEventRepository.class).findById(eventId).orElseThrow()
                    .getPublishedAt()).isNotNull();

            consumer.subscribe(List.of(TOPIC));
            var deliveries = awaitMatchingRecords(consumer, eventId, 2, Duration.ofSeconds(15));
            // First send from A reached Kafka; second send from B after recovery.
            assertThat(deliveries).hasSize(2);
            assertThat(deliveries).allSatisfy(record -> {
                assertThat(record.key()).isEqualTo("STATION-MI-RECOVER");
                assertThat(JSON.readTree(record.value()).path("eventId").asText()).isEqualTo(eventId.toString());
            });
            assertThat(deliveries.get(0).offset()).isLessThan(deliveries.get(1).offset());
        } finally {
            jdbc.execute("DROP FUNCTION IF EXISTS fixture_reject_outbox_publish_mi()");
        }
    }

    @Test
    void shuttingDownInstanceReleasesLocksSoPeerCanClaim() throws Exception {
        UUID eventId = UUID.randomUUID();
        saveVia(instanceA, eventId, "STATION-MI-SHUTDOWN", Instant.parse("2026-12-01T02:20:00Z"));

        CountDownLatch claimed = new CountDownLatch(1);
        CountDownLatch allowClose = new CountDownLatch(1);
        AtomicReference<ConfigurableApplicationContext> ephemeral = new AtomicReference<>();

        var executor = Executors.newSingleThreadExecutor();
        try {
            Future<?> holder = executor.submit(() -> {
                ConfigurableApplicationContext ctx = startInstance("station-relay-ephemeral", freePortUnchecked());
                ephemeral.set(ctx);
                try {
                    claimAndHold(ctx, claimed, allowClose);
                } finally {
                    ctx.close();
                }
            });

            assertTrue(claimed.await(20, TimeUnit.SECONDS), "ephemeral instance did not claim");
            allowClose.countDown();
            holder.get(20, TimeUnit.SECONDS);

            // After shutdown, durable row remains unpublished and claimable by peer.
            OutboxEventEntity retained = instanceA.getBean(OutboxEventRepository.class)
                    .findById(eventId).orElseThrow();
            assertThat(retained.getPublishedAt()).isNull();

            assertThat(instanceB.getBean(OutboxRelayService.class).relayNext()).isTrue();
            assertThat(instanceB.getBean(OutboxEventRepository.class).findById(eventId).orElseThrow()
                    .getPublishedAt()).isNotNull();
        } finally {
            allowClose.countDown();
            ConfigurableApplicationContext ctx = ephemeral.get();
            if (ctx != null && ctx.isActive()) {
                ctx.close();
            }
            executor.shutdownNow();
            assertTrue(executor.awaitTermination(20, TimeUnit.SECONDS));
        }
    }

    private static ConfigurableApplicationContext startInstance(String applicationName, int port) {
        // Program arguments override application.properties defaults (localhost:5434).
        return new SpringApplicationBuilder(StationServiceApplication.class)
                .run(
                        "--spring.application.name=" + applicationName,
                        "--server.port=" + port,
                        "--spring.datasource.url=" + POSTGRES.getJdbcUrl(),
                        "--spring.datasource.username=" + POSTGRES.getUsername(),
                        "--spring.datasource.password=" + POSTGRES.getPassword(),
                        "--spring.kafka.bootstrap-servers=" + KAFKA.getBootstrapServers(),
                        "--voltgrid.kafka.outbox.relay-enabled=false",
                        "--voltgrid.security.require-auth=false",
                        "--voltgrid.ocpp.auth-required=false",
                        "--voltgrid.ocpp.require-secure-transport=false",
                        "--spring.grpc.client.channel.authorization.ssl.enabled=false",
                        "--management.otlp.metrics.export.enabled=false",
                        "--management.endpoints.web.exposure.include=health"
                );
    }

    private static void saveVia(
            ConfigurableApplicationContext context,
            UUID eventId,
            String stationId,
            Instant createdAt
    ) {
        context.getBean(OutboxEventRepository.class).saveAndFlush(new OutboxEventEntity(
                eventId,
                "ChargingStation",
                stationId,
                "StationStatusChanged",
                """
                {"eventId":"%s","stationId":"%s","previousStatus":"OFFLINE","currentStatus":"ONLINE"}
                """.formatted(eventId, stationId),
                createdAt,
                createdAt
        ));
    }

    private static UUID claimAndHold(
            ConfigurableApplicationContext context,
            CountDownLatch claimed,
            CountDownLatch release
    ) {
        TransactionTemplate tx = new TransactionTemplate(context.getBean(PlatformTransactionManager.class));
        return tx.execute(status -> {
            OutboxEventEntity event = context.getBean(OutboxEventRepository.class)
                    .findNextUnpublishedForUpdate()
                    .orElseThrow();
            claimed.countDown();
            try {
                if (!release.await(30, TimeUnit.SECONDS)) {
                    throw new IllegalStateException("Timed out holding multi-instance outbox lock");
                }
            } catch (InterruptedException interrupted) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException(interrupted);
            }
            return event.getId();
        });
    }

    private static UUID claimNext(ConfigurableApplicationContext context) {
        TransactionTemplate tx = new TransactionTemplate(context.getBean(PlatformTransactionManager.class));
        return tx.execute(status -> context.getBean(OutboxEventRepository.class)
                .findNextUnpublishedForUpdate()
                .orElseThrow()
                .getId());
    }

    private static KafkaConsumer<String, String> createConsumer() {
        var properties = new HashMap<String, Object>();
        properties.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, KAFKA.getBootstrapServers());
        properties.put(ConsumerConfig.GROUP_ID_CONFIG, "outbox-multi-instance-" + UUID.randomUUID());
        properties.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");
        properties.put(ConsumerConfig.ENABLE_AUTO_COMMIT_CONFIG, false);
        properties.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
        properties.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
        return new KafkaConsumer<>(properties);
    }

    private static List<ConsumerRecord<String, String>> awaitDistinctEventRecords(
            KafkaConsumer<String, String> consumer,
            List<UUID> eventIds,
            Duration timeout
    ) {
        var wanted = eventIds.stream().map(UUID::toString).toList();
        var matching = new ArrayList<ConsumerRecord<String, String>>();
        var seen = new java.util.HashSet<String>();
        long deadline = System.nanoTime() + timeout.toNanos();
        while (seen.size() < wanted.size() && System.nanoTime() < deadline) {
            for (var record : consumer.poll(Duration.ofMillis(250))) {
                String eventId = JSON.readTree(record.value()).path("eventId").asText();
                if (wanted.contains(eventId) && seen.add(eventId)) {
                    matching.add(record);
                }
            }
        }
        assertThat(seen).containsExactlyInAnyOrderElementsOf(wanted);
        return matching;
    }

    private static List<ConsumerRecord<String, String>> awaitMatchingRecords(
            KafkaConsumer<String, String> consumer,
            UUID eventId,
            int count,
            Duration timeout
    ) {
        var matching = new ArrayList<ConsumerRecord<String, String>>();
        long deadline = System.nanoTime() + timeout.toNanos();
        while (matching.size() < count && System.nanoTime() < deadline) {
            for (var record : consumer.poll(Duration.ofMillis(250))) {
                if (eventId.toString().equals(JSON.readTree(record.value()).path("eventId").asText())) {
                    matching.add(record);
                }
            }
        }
        assertThat(matching).hasSize(count);
        return matching;
    }

    private static int freePort() throws Exception {
        try (ServerSocket socket = new ServerSocket(0)) {
            return socket.getLocalPort();
        }
    }

    private static int freePortUnchecked() {
        try {
            return freePort();
        } catch (Exception exception) {
            throw new IllegalStateException("Unable to allocate local port", exception);
        }
    }
}
