package com.voltgrid.operations.messaging.consumer;

import com.voltgrid.operations.PostgresTestConfiguration;
import com.voltgrid.operations.messaging.idempotency.ProcessedEventReceiptRepository;
import com.voltgrid.operations.projection.station.StationStatusProjectionRepository;
import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.clients.producer.KafkaProducer;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.apache.kafka.common.serialization.StringSerializer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.kafka.KafkaContainer;

import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.fail;

@SpringBootTest
@Testcontainers
@Import({
        PostgresTestConfiguration.class,
        StationStatusTenantReceiptIntegrityE2EIntegrationTests
                .TopicConfiguration.class
})
class StationStatusTenantReceiptIntegrityE2EIntegrationTests {

    private static final String TOPIC =
            "voltgrid.station-status-changed.v1";

    private static final String DLT =
            "voltgrid.station-status-changed.v1.dlt";

    @Container
    static final KafkaContainer KAFKA =
            new KafkaContainer(
                    "apache/kafka:4.2.1"
            );

    @DynamicPropertySource
    static void configureKafka(
            DynamicPropertyRegistry registry
    ) {
        registry.add(
                "spring.kafka.bootstrap-servers",
                KAFKA::getBootstrapServers
        );
    }

    @Autowired
    private StationStatusProjectionRepository projectionRepository;

    @Autowired
    private ProcessedEventReceiptRepository receiptRepository;

    @BeforeEach
    void cleanDatabase() {
        receiptRepository.deleteAll();
        projectionRepository.deleteAll();
    }

    @Test
    void shouldPreserveTenantProjectionAndRouteForeignEventToDltWithoutReceipt()
            throws Exception {

        var stationId =
                "STATION-TENANT-E2E-001";

        var ownedEventId =
                UUID.randomUUID();

        var ownedPayload =
                """
                {
                  "eventId": "%s",
                  "stationId": "%s",
                  "organizationId": "org-alpha",
                  "previousStatus": "OFFLINE",
                  "currentStatus": "ONLINE",
                  "occurredAt": "2026-12-01T10:00:00Z",
                  "sequenceNumber": 1
                }
                """
                        .formatted(
                                ownedEventId,
                                stationId
                        );

        var foreignEventId =
                UUID.randomUUID();

        var foreignPayload =
                """
                {
                  "eventId": "%s",
                  "stationId": "%s",
                  "organizationId": "org-beta",
                  "previousStatus": "ONLINE",
                  "currentStatus": "UNAVAILABLE",
                  "occurredAt": "2026-12-01T10:05:00Z",
                  "sequenceNumber": 2
                }
                """
                        .formatted(
                                foreignEventId,
                                stationId
                        );

        var replayEventId =
                UUID.randomUUID();

        var replayPayload =
                """
                {
                  "eventId": "%s",
                  "stationId": "%s",
                  "organizationId": "org-alpha",
                  "previousStatus": "ONLINE",
                  "currentStatus": "UNAVAILABLE",
                  "occurredAt": "2026-12-01T10:10:00Z",
                  "sequenceNumber": 2
                }
                """
                        .formatted(
                                replayEventId,
                                stationId
                        );

        try (
                var producer =
                        createProducer()
        ) {
            producer.send(
                    new ProducerRecord<>(
                            TOPIC,
                            stationId,
                            ownedPayload
                    )
            ).get();
        }

        awaitProjection(
                stationId,
                Duration.ofSeconds(
                        10
                )
        );

        try (
                var producer =
                        createProducer();
                var dltConsumer =
                        createDltConsumer()
        ) {
            dltConsumer.subscribe(
                    List.of(
                            DLT
                    )
            );

            producer.send(
                    new ProducerRecord<>(
                            TOPIC,
                            stationId,
                            foreignPayload
                    )
            ).get();

            var deadLetterRecord =
                    awaitRecord(
                            dltConsumer,
                            stationId,
                            Duration.ofSeconds(
                                    15
                            )
                    );

            assertThat(
                    deadLetterRecord.value()
            ).isEqualTo(
                    foreignPayload
            );
        }

        assertThat(
                receiptRepository.existsById(
                        foreignEventId
                )
        ).isFalse();

        var afterForeign =
                projectionRepository
                        .findById(
                                stationId
                        )
                        .orElseThrow();

        assertThat(
                afterForeign.getOrganizationId()
        ).isEqualTo(
                "org-alpha"
        );

        assertThat(
                afterForeign.getCurrentStatus()
        ).isEqualTo(
                "ONLINE"
        );

        assertThat(
                afterForeign.getLastEventId()
        ).isEqualTo(
                ownedEventId
        );

        assertThat(
                afterForeign.getStatusChangedAt()
        ).isEqualTo(
                Instant.parse(
                        "2026-12-01T10:00:00Z"
                )
        );

        try (
                var producer =
                        createProducer()
        ) {
            producer.send(
                    new ProducerRecord<>(
                            TOPIC,
                            stationId,
                            replayPayload
                    )
            ).get();
        }

        awaitLastEventId(
                stationId,
                replayEventId,
                Duration.ofSeconds(
                        10
                )
        );

        var afterReplay =
                projectionRepository
                        .findById(
                                stationId
                        )
                        .orElseThrow();

        assertThat(
                afterReplay.getOrganizationId()
        ).isEqualTo(
                "org-alpha"
        );

        assertThat(
                afterReplay.getCurrentStatus()
        ).isEqualTo(
                "UNAVAILABLE"
        );

        assertThat(
                afterReplay.getLastEventId()
        ).isEqualTo(
                replayEventId
        );

        assertThat(
                receiptRepository.existsById(
                        ownedEventId
                )
        ).isTrue();

        assertThat(
                receiptRepository.existsById(
                        replayEventId
                )
        ).isTrue();

        assertThat(
                receiptRepository.existsById(
                        foreignEventId
                )
        ).isFalse();

        assertThat(
                receiptRepository.count()
        ).isEqualTo(
                2
        );
    }

    private KafkaProducer<String, String> createProducer() {
        var properties =
                new HashMap<String, Object>();

        properties.put(
                ProducerConfig.BOOTSTRAP_SERVERS_CONFIG,
                KAFKA.getBootstrapServers()
        );

        properties.put(
                ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG,
                StringSerializer.class
        );

        properties.put(
                ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG,
                StringSerializer.class
        );

        properties.put(
                ProducerConfig.ACKS_CONFIG,
                "all"
        );

        return new KafkaProducer<>(
                properties
        );
    }

    private KafkaConsumer<String, String> createDltConsumer() {
        var properties =
                new HashMap<String, Object>();

        properties.put(
                ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG,
                KAFKA.getBootstrapServers()
        );

        properties.put(
                ConsumerConfig.GROUP_ID_CONFIG,
                "operations-tenant-receipt-test-"
                        + UUID.randomUUID()
        );

        properties.put(
                ConsumerConfig.AUTO_OFFSET_RESET_CONFIG,
                "earliest"
        );

        properties.put(
                ConsumerConfig.ENABLE_AUTO_COMMIT_CONFIG,
                false
        );

        properties.put(
                ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG,
                StringDeserializer.class
        );

        properties.put(
                ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG,
                StringDeserializer.class
        );

        return new KafkaConsumer<>(
                properties
        );
    }

    private org.apache.kafka.clients.consumer.ConsumerRecord<
            String,
            String
            > awaitRecord(
            KafkaConsumer<String, String> consumer,
            String expectedKey,
            Duration timeout
    ) {
        var deadline =
                System.nanoTime()
                        + timeout.toNanos();

        while (System.nanoTime() < deadline) {
            var records =
                    consumer.poll(
                            Duration.ofMillis(
                                    250
                            )
                    );

            for (var record : records) {
                if (expectedKey.equals(
                        record.key()
                )) {
                    return record;
                }
            }
        }

        fail(
                "Timed out waiting for DLT record with key "
                        + expectedKey
        );

        return null;
    }

    private void awaitProjection(
            String stationId,
            Duration timeout
    ) throws InterruptedException {

        var deadline =
                System.nanoTime()
                        + timeout.toNanos();

        while (System.nanoTime() < deadline) {
            if (projectionRepository.existsById(
                    stationId
            )) {
                return;
            }

            Thread.sleep(
                    100
            );
        }

        fail(
                "Timed out waiting for station projection "
                        + stationId
        );
    }

    private void awaitLastEventId(
            String stationId,
            UUID expectedEventId,
            Duration timeout
    ) throws InterruptedException {

        var deadline =
                System.nanoTime()
                        + timeout.toNanos();

        while (System.nanoTime() < deadline) {
            var projection =
                    projectionRepository.findById(
                            stationId
                    );

            if (projection.isPresent()
                    && expectedEventId.equals(
                    projection.get().getLastEventId()
            )) {
                return;
            }

            Thread.sleep(
                    100
            );
        }

        fail(
                "Timed out waiting for lastEventId "
                        + expectedEventId
        );
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class TopicConfiguration {

        @Bean
        NewTopic stationStatusTopic() {
            return TopicBuilder
                    .name(
                            TOPIC
                    )
                    .partitions(
                            1
                    )
                    .replicas(
                            1
                    )
                    .build();
        }

        @Bean
        NewTopic stationStatusDeadLetterTopic() {
            return TopicBuilder
                    .name(
                            DLT
                    )
                    .partitions(
                            1
                    )
                    .replicas(
                            1
                    )
                    .build();
        }
    }
}
