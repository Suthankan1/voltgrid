package com.voltgrid.station.messaging.outbox;

import org.apache.kafka.clients.admin.AdminClient;
import org.apache.kafka.clients.admin.AdminClientConfig;
import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.kafka.KafkaContainer;
import org.testcontainers.postgresql.PostgreSQLContainer;
import tools.jackson.databind.json.JsonMapper;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Live broker/database container outage and recovery for the Station outbox relay.
 * Complements acknowledgement-before-commit coverage in {@link OutboxRelayIntegrationTests}.
 */
@SpringBootTest(properties = {
        "voltgrid.kafka.outbox.relay-enabled=false",
        "voltgrid.security.require-auth=false",
        "voltgrid.kafka.outbox.publish-timeout=2s",
        "spring.datasource.hikari.connection-timeout=3000",
        "spring.datasource.hikari.validation-timeout=2000"
})
@Testcontainers
class OutboxInfrastructureOutageRecoveryIntegrationTests {

    private static final String TOPIC = "voltgrid.station-status-changed.v1";

    @Container
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:18.6")
            .withDatabaseName("voltgrid_station")
            .withUsername("voltgrid")
            .withPassword("voltgrid_dev");

    @Container
    static final KafkaContainer KAFKA = new KafkaContainer("apache/kafka:4.2.1");

    @DynamicPropertySource
    static void configureInfrastructure(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
        registry.add("spring.kafka.bootstrap-servers", KAFKA::getBootstrapServers);
    }

    @BeforeAll
    static void createTopic() throws Exception {
        try (var admin = AdminClient.create(Map.of(
                AdminClientConfig.BOOTSTRAP_SERVERS_CONFIG, KAFKA.getBootstrapServers()))) {
            admin.createTopics(List.of(new NewTopic(TOPIC, 1, (short) 1))).all().get();
        }
    }

    @Autowired
    private OutboxEventRepository outboxEventRepository;

    @Autowired
    private OutboxRelayService outboxRelayService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private JsonMapper jsonMapper;

    @BeforeEach
    void cleanDatabase() {
        outboxEventRepository.deleteAll();
    }

    @Test
    void brokerPauseLeavesEventUnpublishedThenRecoversAfterUnpause() throws Exception {
        UUID eventId = UUID.randomUUID();
        Instant now = Instant.now();
        outboxEventRepository.saveAndFlush(new OutboxEventEntity(
                eventId,
                "ChargingStation",
                "STATION-BROKER-OUTAGE",
                "StationStatusChanged",
                """
                {"eventId":"%s","stationId":"STATION-BROKER-OUTAGE","previousStatus":"OFFLINE","currentStatus":"ONLINE"}
                """.formatted(eventId),
                now,
                now
        ));

        KAFKA.getDockerClient().pauseContainerCmd(KAFKA.getContainerId()).exec();
        try {
            assertThat(outboxRelayService.relayNext()).isFalse();
            OutboxEventEntity afterPause = outboxEventRepository.findById(eventId).orElseThrow();
            assertThat(afterPause.getPublishedAt()).isNull();
            assertThat(afterPause.getRetryCount()).isGreaterThanOrEqualTo(1);
            assertThat(afterPause.getLastError()).isNotBlank();
        } finally {
            KAFKA.getDockerClient().unpauseContainerCmd(KAFKA.getContainerId()).exec();
        }

        // Clear backoff window so recovery is immediate after the broker returns.
        jdbcTemplate.update("""
                UPDATE outbox_events
                SET retry_count = 0, last_attempted_at = NULL, last_error = NULL
                WHERE id = ?
                """, eventId);

        assertThat(outboxRelayService.relayNext()).isTrue();
        assertThat(outboxEventRepository.findById(eventId).orElseThrow().getPublishedAt()).isNotNull();

        try (var consumer = createConsumer()) {
            consumer.subscribe(List.of(TOPIC));
            var records = awaitRecords(consumer, eventId, 1);
            assertThat(records.getFirst().key()).isEqualTo("STATION-BROKER-OUTAGE");
            assertThat(jsonMapper.readTree(records.getFirst().value()).path("eventId").asText())
                    .isEqualTo(eventId.toString());
        }
    }

    private KafkaConsumer<String, String> createConsumer() {
        var properties = new HashMap<String, Object>();
        properties.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, KAFKA.getBootstrapServers());
        properties.put(ConsumerConfig.GROUP_ID_CONFIG, "outbox-outage-" + UUID.randomUUID());
        properties.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");
        properties.put(ConsumerConfig.ENABLE_AUTO_COMMIT_CONFIG, false);
        properties.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
        properties.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
        return new KafkaConsumer<>(properties);
    }

    private List<ConsumerRecord<String, String>> awaitRecords(
            KafkaConsumer<String, String> consumer,
            UUID eventId,
            int count
    ) {
        var matching = new ArrayList<ConsumerRecord<String, String>>();
        long deadline = System.nanoTime() + Duration.ofSeconds(20).toNanos();
        while (matching.size() < count && System.nanoTime() < deadline) {
            for (var record : consumer.poll(Duration.ofMillis(250))) {
                if (eventId.toString().equals(jsonMapper.readTree(record.value()).path("eventId").asText())) {
                    matching.add(record);
                }
            }
        }
        assertThat(matching).hasSize(count);
        return matching;
    }
}
