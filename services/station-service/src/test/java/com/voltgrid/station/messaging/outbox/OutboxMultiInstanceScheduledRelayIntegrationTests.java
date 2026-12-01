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
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Independently scheduled multi-instance outbox relay.
 *
 * Two Spring contexts enable {@link OutboxRelayScheduler} against shared
 * PostgreSQL and Kafka. Unlike
 * {@link OutboxMultiInstanceRelayOwnershipIntegrationTests}, this suite does
 * not call {@code relayNext} manually — the real schedulers own progress.
 */
@Testcontainers
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class OutboxMultiInstanceScheduledRelayIntegrationTests {

    private static final String TOPIC = "voltgrid.station-status-changed.v1";
    private static final String STATION_A = "STATION-SCHED-A";
    private static final String STATION_B = "STATION-SCHED-B";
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
    void startIndependentlyScheduledInstances() throws Exception {
        try (var admin = AdminClient.create(Map.of(
                AdminClientConfig.BOOTSTRAP_SERVERS_CONFIG, KAFKA.getBootstrapServers()))) {
            admin.createTopics(List.of(new NewTopic(TOPIC, 3, (short) 1))).all().get();
        }

        instanceA = startScheduledInstance("station-scheduled-relay-a", freePort());
        instanceB = startScheduledInstance("station-scheduled-relay-b", freePort());

        assertThat(instanceA).isNotSameAs(instanceB);
        assertThat(instanceA.getBean(OutboxRelayScheduler.class))
                .isNotSameAs(instanceB.getBean(OutboxRelayScheduler.class));
        assertThat(instanceA.getBean(OutboxRelayService.class))
                .isNotSameAs(instanceB.getBean(OutboxRelayService.class));
    }

    @AfterAll
    void stopIndependentlyScheduledInstances() {
        if (instanceB != null && instanceB.isActive()) {
            instanceB.close();
        }
        if (instanceA != null && instanceA.isActive()) {
            instanceA.close();
        }
    }

    @BeforeEach
    void ensureBothSchedulersAndDrainOutbox() {
        if (instanceA == null || !instanceA.isActive()) {
            instanceA = startScheduledInstance(
                    "station-scheduled-relay-a",
                    freePortUnchecked()
            );
        }
        if (instanceB == null || !instanceB.isActive()) {
            instanceB = startScheduledInstance(
                    "station-scheduled-relay-b",
                    freePortUnchecked()
            );
        }

        OutboxEventRepository repository = instanceA.getBean(OutboxEventRepository.class);
        repository.deleteAll();
        awaitCondition(
                Duration.ofSeconds(10),
                () -> repository.countByPublishedAtIsNull() == 0
                        && repository.count() == 0,
                "outbox did not drain before test"
        );
    }

    @Test
    void dualSchedulersPreserveSameAggregateKafkaOrderWhileDrainingOtherAggregates() {
        UUID eventOneId = UUID.fromString("00000000-0000-4000-8000-000000000141");
        UUID eventTwoId = UUID.fromString("00000000-0000-4000-8000-000000000142");
        UUID eventThreeId = UUID.fromString("00000000-0000-4000-8000-000000000143");

        saveVia(instanceA, eventOneId, STATION_A, Instant.parse("2026-12-01T12:00:00Z"));
        saveVia(instanceA, eventTwoId, STATION_A, Instant.parse("2026-12-01T12:00:01Z"));
        saveVia(instanceA, eventThreeId, STATION_B, Instant.parse("2026-12-01T12:00:02Z"));

        awaitPublished(List.of(eventOneId, eventTwoId, eventThreeId));

        try (var consumer = createConsumer()) {
            consumer.subscribe(List.of(TOPIC));
            var records = awaitDistinctEventRecords(
                    consumer,
                    List.of(eventOneId, eventTwoId, eventThreeId),
                    Duration.ofSeconds(20)
            );

            var stationARecords = records.stream()
                    .filter(record -> STATION_A.equals(record.key()))
                    .sorted(Comparator.comparingLong(ConsumerRecord::offset))
                    .toList();

            assertThat(stationARecords).hasSize(2);
            assertThat(JSON.readTree(stationARecords.get(0).value()).path("eventId").asText())
                    .isEqualTo(eventOneId.toString());
            assertThat(JSON.readTree(stationARecords.get(1).value()).path("eventId").asText())
                    .isEqualTo(eventTwoId.toString());
            assertThat(stationARecords.get(0).offset())
                    .isLessThan(stationARecords.get(1).offset());

            assertThat(records)
                    .extracting(ConsumerRecord::key)
                    .contains(STATION_B);
        }
    }

    @Test
    void survivingSchedulerDrainsRemainingEventsAfterPeerContextDies() {
        assertThat(instanceA.isActive()).isTrue();
        instanceA.close();
        assertThat(instanceA.isActive()).isFalse();
        assertThat(instanceB.isActive()).isTrue();
        assertThat(instanceB.getBean(OutboxRelayScheduler.class)).isNotNull();

        UUID firstId = UUID.fromString("00000000-0000-4000-8000-000000000151");
        UUID secondId = UUID.fromString("00000000-0000-4000-8000-000000000152");
        UUID thirdId = UUID.fromString("00000000-0000-4000-8000-000000000153");

        saveVia(instanceB, firstId, "STATION-SURVIVOR-1", Instant.parse("2026-12-01T12:10:00Z"));
        saveVia(instanceB, secondId, "STATION-SURVIVOR-1", Instant.parse("2026-12-01T12:10:01Z"));
        saveVia(instanceB, thirdId, "STATION-SURVIVOR-2", Instant.parse("2026-12-01T12:10:02Z"));

        awaitPublished(List.of(firstId, secondId, thirdId));

        try (var consumer = createConsumer()) {
            consumer.subscribe(List.of(TOPIC));
            var records = awaitDistinctEventRecords(
                    consumer,
                    List.of(firstId, secondId, thirdId),
                    Duration.ofSeconds(20)
            );

            var sameAggregate = records.stream()
                    .filter(record -> "STATION-SURVIVOR-1".equals(record.key()))
                    .sorted(Comparator.comparingLong(ConsumerRecord::offset))
                    .toList();

            assertThat(sameAggregate).hasSize(2);
            assertThat(JSON.readTree(sameAggregate.get(0).value()).path("eventId").asText())
                    .isEqualTo(firstId.toString());
            assertThat(JSON.readTree(sameAggregate.get(1).value()).path("eventId").asText())
                    .isEqualTo(secondId.toString());
        }
    }

    @Test
    void peerSchedulersRecoverRowAfterClaimingContextDiesWhileHoldingLock() throws Exception {
        UUID eventId = UUID.fromString("00000000-0000-4000-8000-000000000171");

        // Pause live schedulers so the unpublished row cannot be drained before the
        // ephemeral context obtains FOR UPDATE.
        instanceA.close();
        instanceB.close();

        ConfigurableApplicationContext seeder = startInstance(
                "station-scheduled-relay-seeder",
                freePortUnchecked(),
                false
        );
        try {
            saveVia(seeder, eventId, "STATION-SCHED-DEATH", Instant.parse("2026-12-01T12:30:00Z"));
        } finally {
            seeder.close();
        }

        CountDownLatch claimed = new CountDownLatch(1);
        CountDownLatch release = new CountDownLatch(1);
        AtomicReference<ConfigurableApplicationContext> ephemeral = new AtomicReference<>();
        AtomicReference<Throwable> holderError = new AtomicReference<>();
        var executor = Executors.newSingleThreadExecutor();
        try {
            var holder = executor.submit(() -> {
                ConfigurableApplicationContext ctx = startInstance(
                        "station-scheduled-relay-holder",
                        freePortUnchecked(),
                        false
                );
                ephemeral.set(ctx);
                try {
                    claimAndHold(ctx, claimed, release);
                } catch (Throwable throwable) {
                    holderError.set(throwable);
                } finally {
                    if (ctx.isActive()) {
                        ctx.close();
                    }
                }
            });

            assertTrue(
                    claimed.await(15, TimeUnit.SECONDS),
                    "ephemeral context did not claim the outbox row"
            );

            // Bring dual schedulers back while the claim is still held, then kill the
            // claiming context so PostgreSQL releases the row to the live peers.
            instanceA = startScheduledInstance(
                    "station-scheduled-relay-a",
                    freePortUnchecked()
            );
            instanceB = startScheduledInstance(
                    "station-scheduled-relay-b",
                    freePortUnchecked()
            );

            ConfigurableApplicationContext ctx = ephemeral.get();
            ctx.close();
            release.countDown();
            holder.get(15, TimeUnit.SECONDS);

            assertThat(instanceA.isActive()).isTrue();
            assertThat(instanceB.isActive()).isTrue();
            awaitPublished(List.of(eventId));

            try (var consumer = createConsumer()) {
                consumer.subscribe(List.of(TOPIC));
                var records = awaitDistinctEventRecords(
                        consumer,
                        List.of(eventId),
                        Duration.ofSeconds(20)
                );
                assertThat(records).hasSize(1);
                assertThat(records.get(0).key()).isEqualTo("STATION-SCHED-DEATH");
            }
        } finally {
            release.countDown();
            ConfigurableApplicationContext ctx = ephemeral.get();
            if (ctx != null && ctx.isActive()) {
                ctx.close();
            }
            executor.shutdownNow();
            assertTrue(executor.awaitTermination(15, TimeUnit.SECONDS));
        }

        if (holderError.get() != null) {
            assertThat(holderError.get().toString()).containsAnyOf(
                    "closed",
                    "rollback",
                    "cancel",
                    "Connection",
                    "transaction"
            );
        }
    }

    @Test
    void dualSchedulersPublishDistinctAggregateEventsWithoutSilentLoss() {
        List<UUID> eventIds = new ArrayList<>();
        List<String> stationIds = new ArrayList<>();
        for (int index = 0; index < 8; index++) {
            UUID eventId = UUID.fromString(
                    "00000000-0000-4000-8000-00000000016" + index
            );
            String stationId = "STATION-SCHED-LOAD-" + index;
            eventIds.add(eventId);
            stationIds.add(stationId);
            saveVia(
                    index % 2 == 0 ? instanceA : instanceB,
                    eventId,
                    stationId,
                    Instant.parse("2026-12-01T12:20:0" + index + "Z")
            );
        }

        awaitPublished(eventIds);

        try (var consumer = createConsumer()) {
            consumer.subscribe(List.of(TOPIC));
            var records = awaitDistinctEventRecords(consumer, eventIds, Duration.ofSeconds(20));
            assertThat(records).hasSize(eventIds.size());
            assertThat(records)
                    .extracting(ConsumerRecord::key)
                    .containsExactlyInAnyOrderElementsOf(stationIds);
        }
    }

    private OutboxEventRepository survivingRepository() {
        if (instanceA != null && instanceA.isActive()) {
            return instanceA.getBean(OutboxEventRepository.class);
        }
        return instanceB.getBean(OutboxEventRepository.class);
    }

    private void awaitPublished(List<UUID> eventIds) {
        OutboxEventRepository repository = survivingRepository();
        awaitCondition(
                Duration.ofSeconds(20),
                () -> {
                    for (UUID eventId : eventIds) {
                        var event = repository.findById(eventId).orElse(null);
                        if (event == null || event.getPublishedAt() == null) {
                            return false;
                        }
                    }
                    return repository.countByPublishedAtIsNull() == 0;
                },
                "scheduled relays did not publish all outbox events"
        );
    }

    private static void awaitCondition(
            Duration timeout,
            Condition condition,
            String failureMessage
    ) {
        long deadline = System.nanoTime() + timeout.toNanos();
        AssertionError lastFailure = null;
        while (System.nanoTime() < deadline) {
            try {
                if (condition.matches()) {
                    return;
                }
                lastFailure = null;
            } catch (AssertionError assertionError) {
                lastFailure = assertionError;
            }
            try {
                Thread.sleep(50L);
            } catch (InterruptedException interrupted) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException("Interrupted while waiting: " + failureMessage);
            }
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

    private static ConfigurableApplicationContext startScheduledInstance(
            String applicationName,
            int port
    ) {
        return startInstance(applicationName, port, true);
    }

    private static ConfigurableApplicationContext startInstance(
            String applicationName,
            int port,
            boolean relayEnabled
    ) {
        return new SpringApplicationBuilder(StationServiceApplication.class)
                .run(
                        "--spring.application.name=" + applicationName,
                        "--server.port=" + port,
                        "--spring.datasource.url=" + POSTGRES.getJdbcUrl(),
                        "--spring.datasource.username=" + POSTGRES.getUsername(),
                        "--spring.datasource.password=" + POSTGRES.getPassword(),
                        "--spring.kafka.bootstrap-servers=" + KAFKA.getBootstrapServers(),
                        "--voltgrid.kafka.outbox.relay-enabled=" + relayEnabled,
                        "--voltgrid.kafka.outbox.poll-delay-ms=50",
                        "--voltgrid.kafka.outbox.max-events-per-poll=10",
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

    private static UUID claimAndHold(
            ConfigurableApplicationContext context,
            CountDownLatch claimed,
            CountDownLatch release
    ) {
        TransactionTemplate tx = new TransactionTemplate(
                context.getBean(PlatformTransactionManager.class)
        );
        return tx.execute(status -> {
            OutboxEventEntity event = context.getBean(OutboxEventRepository.class)
                    .findNextUnpublishedForUpdate()
                    .orElseThrow();
            claimed.countDown();
            try {
                if (!release.await(30, TimeUnit.SECONDS)) {
                    throw new IllegalStateException("Timed out holding scheduled-relay outbox lock");
                }
            } catch (InterruptedException interrupted) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException(interrupted);
            }
            return event.getId();
        });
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

    private static KafkaConsumer<String, String> createConsumer() {
        var properties = new HashMap<String, Object>();
        properties.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, KAFKA.getBootstrapServers());
        properties.put(ConsumerConfig.GROUP_ID_CONFIG, "outbox-scheduled-mi-" + UUID.randomUUID());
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
