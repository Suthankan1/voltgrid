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
import org.apache.kafka.common.errors.TimeoutException;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.apache.kafka.common.serialization.StringSerializer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.core.ProducerFactory;
import org.springframework.kafka.support.SendResult;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.kafka.KafkaContainer;

import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.fail;

@SpringBootTest
@Testcontainers
@Import({
        PostgresTestConfiguration.class,
        StationStatusDeadLetterUnavailableE2EIntegrationTests
                .TopicConfiguration.class,
        StationStatusDeadLetterUnavailableE2EIntegrationTests
                .DltAvailabilityConfiguration.class
})
class StationStatusDeadLetterUnavailableE2EIntegrationTests {

    private static final String TOPIC =
            "voltgrid.station-status-changed.v1";

    private static final String DLT =
            "voltgrid.station-status-changed.v1.dlt";

    private static final AtomicBoolean DLT_AVAILABLE =
            new AtomicBoolean(
                    false
            );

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
        DLT_AVAILABLE.set(
                false
        );
    }

    @Test
    void shouldBlockPartitionUntilDeadLetterPublishSucceeds()
            throws Exception {

        var partitionKey =
                "STATION-DLT-UNAVAIL-001";

        var malformedPayload =
                """
                {
                  "eventId": "not-a-uuid",
                  "stationId": "STATION-DLT-UNAVAIL-001",
                  "organizationId": "org-alpha",
                  "previousStatus": "OFFLINE",
                  "currentStatus": "ONLINE",
                  "occurredAt": "2026-12-01T09:00:00Z"
                }
                """;

        var validEventId =
                UUID.randomUUID();

        var validPayload =
                """
                {
                  "eventId": "%s",
                  "stationId": "STATION-DLT-UNAVAIL-001",
                  "organizationId": "org-alpha",
                  "previousStatus": "OFFLINE",
                  "currentStatus": "ONLINE",
                  "occurredAt": "2026-12-01T09:01:00Z"
                }
                """
                        .formatted(
                                validEventId
                        );

        try (
                var producer =
                        createProducer()
        ) {
            producer.send(
                    new ProducerRecord<>(
                            TOPIC,
                            partitionKey,
                            malformedPayload
                    )
            ).get();

            producer.send(
                    new ProducerRecord<>(
                            TOPIC,
                            partitionKey,
                            validPayload
                    )
            ).get();
        }

        Thread.sleep(
                2_500
        );

        assertThat(
                projectionRepository.count()
        ).isZero();

        assertThat(
                receiptRepository.count()
        ).isZero();

        try (
                var dltConsumer =
                        createDltConsumer()
        ) {
            dltConsumer.subscribe(
                    List.of(
                            DLT
                    )
            );

            assertNoDltRecord(
                    dltConsumer,
                    partitionKey,
                    Duration.ofSeconds(
                            2
                    )
            );

            DLT_AVAILABLE.set(
                    true
            );

            var deadLetterRecord =
                    awaitRecord(
                            dltConsumer,
                            partitionKey,
                            Duration.ofSeconds(
                                    15
                            )
                    );

            assertThat(
                    deadLetterRecord.value()
            ).isEqualTo(
                    malformedPayload
            );
        }

        awaitProjection(
                partitionKey,
                Duration.ofSeconds(
                        15
                )
        );

        var projection =
                projectionRepository
                        .findById(
                                partitionKey
                        )
                        .orElseThrow();

        assertThat(
                projection.getOrganizationId()
        ).isEqualTo(
                "org-alpha"
        );

        assertThat(
                projection.getCurrentStatus()
        ).isEqualTo(
                "ONLINE"
        );

        assertThat(
                projection.getLastEventId()
        ).isEqualTo(
                validEventId
        );

        assertThat(
                receiptRepository.existsById(
                        validEventId
                )
        ).isTrue();

        assertThat(
                receiptRepository.count()
        ).isEqualTo(
                1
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
                "operations-dlt-unavailable-test-"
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

    private void assertNoDltRecord(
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
                    fail(
                            "DLT record published while DLT was marked unavailable"
                    );
                }
            }
        }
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

    @TestConfiguration(proxyBeanMethods = false)
    static class DltAvailabilityConfiguration {

        @Bean
        @Primary
        KafkaTemplate<String, String> dltGatedKafkaTemplate(
                ProducerFactory<String, String> producerFactory
        ) {
            return new KafkaTemplate<>(
                    producerFactory
            ) {
                @Override
                public CompletableFuture<SendResult<String, String>> send(
                        ProducerRecord<String, String> record
                ) {
                    if (record.topic() != null
                            && record.topic().endsWith(".dlt")
                            && !DLT_AVAILABLE.get()) {
                        return CompletableFuture.failedFuture(
                                new TimeoutException(
                                        "synthetic DLT unavailable"
                                )
                        );
                    }

                    return super.send(
                            record
                    );
                }
            };
        }
    }
}
