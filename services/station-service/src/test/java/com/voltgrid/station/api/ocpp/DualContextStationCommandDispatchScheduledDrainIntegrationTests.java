package com.voltgrid.station.api.ocpp;

import com.voltgrid.station.StationServiceApplication;
import com.voltgrid.station.application.AuthorizationClient;
import com.voltgrid.station.application.AuthorizationOutcome;
import com.voltgrid.station.application.AuthorizationReasonCode;
import com.voltgrid.station.application.AuthorizationResult;
import com.voltgrid.station.application.OcppCommandSender;
import com.voltgrid.station.application.StationCommandDispatchRelay;
import com.voltgrid.station.application.StationCommandDispatchScheduler;
import com.voltgrid.station.application.StationCommandService;
import com.voltgrid.station.application.StationWriter;
import com.voltgrid.station.domain.ChargingStation;
import com.voltgrid.station.domain.CommandStatus;
import com.voltgrid.station.domain.StationStatus;
import com.voltgrid.station.infrastructure.persistence.jpa.StationCommandDispatchRepository;
import com.voltgrid.station.infrastructure.persistence.jpa.StationCommandJpaRepository;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.kafka.KafkaContainer;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.net.ServerSocket;
import java.time.Duration;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Dual-context scheduled dispatch drain: both Spring contexts enable
 * {@link StationCommandDispatchScheduler} against shared PostgreSQL. Unlike
 * {@link DualContextStationCommandDispatchOwnershipIntegrationTests}, this suite
 * does not call {@code recoverNext} manually — the real schedulers own progress.
 */
@Testcontainers
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class DualContextStationCommandDispatchScheduledDrainIntegrationTests {

    private static final String STATION_ID = "STATION-DUAL-SCHED-001";

    @Container
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:18.6")
            .withDatabaseName("voltgrid_station")
            .withUsername("voltgrid")
            .withPassword("voltgrid_dev");

    @Container
    static final KafkaContainer KAFKA = new KafkaContainer("apache/kafka:4.2.1");

    private ConfigurableApplicationContext instanceA;
    private ConfigurableApplicationContext instanceB;

    private final AtomicInteger sendAttempts = new AtomicInteger();
    private final CopyOnWriteArrayList<String> outbound = new CopyOnWriteArrayList<>();

    @BeforeAll
    void startIndependentlyScheduledInstances() throws Exception {
        instanceA = startScheduledInstance("station-dispatch-sched-a", freePort());
        instanceB = startScheduledInstance("station-dispatch-sched-b", freePort());
        assertThat(instanceA.getBean(StationCommandDispatchScheduler.class))
                .isNotSameAs(instanceB.getBean(StationCommandDispatchScheduler.class));
        assertThat(instanceA.getBean(StationCommandDispatchRelay.class))
                .isNotSameAs(instanceB.getBean(StationCommandDispatchRelay.class));
    }

    @AfterAll
    void stopIndependentlyScheduledInstances() {
        if (instanceB != null) {
            instanceB.close();
        }
        if (instanceA != null) {
            instanceA.close();
        }
    }

    @BeforeEach
    void seedStation() {
        sendAttempts.set(0);
        outbound.clear();
        instanceA.getBean(StationWriter.class)
                .save(new ChargingStation(STATION_ID, "Dual Scheduled Drain", StationStatus.ONLINE));
    }

    @Test
    void independentlyScheduledContextsDrainRecoverableCommandOnce() throws Exception {
        StationCommandService commandsA = instanceA.getBean(StationCommandService.class);
        commandsA.setCommandSender(throwingSender());

        var command = commandsA.requestStartTransaction(
                STATION_ID, 1, "RFID-SCHED-1", "44001", "sched-drain-" + UUID.randomUUID());
        assertThat(command.status()).isEqualTo(CommandStatus.REQUESTED);
        assertThat(instanceA.getBean(StationCommandDispatchRepository.class)
                .findById(command.id()).orElseThrow().getPublishedAt()).isNull();

        sendAttempts.set(0);
        outbound.clear();
        OcppCommandSender tracking = trackingSender();
        instanceA.getBean(StationCommandDispatchRelay.class).setCommandSender(tracking);
        instanceB.getBean(StationCommandDispatchRelay.class).setCommandSender(tracking);

        awaitCondition(Duration.ofSeconds(20), () -> {
            var status = instanceB.getBean(StationCommandJpaRepository.class)
                    .findById(command.id()).map(entity -> entity.getStatus()).orElse(null);
            return status == CommandStatus.PENDING && sendAttempts.get() >= 1;
        }, "scheduled drain did not advance command to PENDING");

        // Allow a second poll cycle to prove the peer does not re-send.
        Thread.sleep(1500);
        assertThat(sendAttempts.get()).isEqualTo(1);
        assertThat(outbound).containsExactly(command.messageId());
        assertThat(instanceA.getBean(StationCommandDispatchRepository.class)
                .findById(command.id()).orElseThrow().getPublishedAt()).isNotNull();
        assertThat(instanceB.getBean(StationCommandJpaRepository.class)
                .findById(command.id()).orElseThrow().getStatus())
                .isEqualTo(CommandStatus.PENDING);
    }

    private OcppCommandSender trackingSender() {
        return new OcppCommandSender() {
            @Override
            public boolean sendCall(String stationId, String messageId, String action, String payloadJson) {
                sendAttempts.incrementAndGet();
                outbound.add(messageId);
                return true;
            }

            @Override
            public boolean isStationConnected(String stationId) {
                return true;
            }
        };
    }

    private OcppCommandSender throwingSender() {
        return new OcppCommandSender() {
            @Override
            public boolean sendCall(String stationId, String messageId, String action, String payloadJson) {
                throw new IllegalStateException("connection dropped before the call was written");
            }

            @Override
            public boolean isStationConnected(String stationId) {
                return false;
            }
        };
    }

    private static void awaitCondition(Duration timeout, java.util.function.BooleanSupplier condition, String message)
            throws InterruptedException {
        long deadline = System.nanoTime() + timeout.toNanos();
        while (System.nanoTime() < deadline) {
            if (condition.getAsBoolean()) {
                return;
            }
            Thread.sleep(50);
        }
        throw new AssertionError(message);
    }

    private static ConfigurableApplicationContext startScheduledInstance(String applicationName, int port) {
        return new SpringApplicationBuilder(StationServiceApplication.class, AcceptAllAuthorizationConfiguration.class)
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
                        "--voltgrid.authorization.required-for-remote-start=true",
                        "--voltgrid.station.command-dispatch.recovery-enabled=true",
                        "--voltgrid.station.command-dispatch.poll-delay-ms=200",
                        "--voltgrid.station.command-timeout.enabled=false",
                        "--spring.main.allow-bean-definition-overriding=true",
                        "--spring.grpc.client.channel.authorization.ssl.enabled=false",
                        "--management.otlp.metrics.export.enabled=false",
                        "--management.endpoints.web.exposure.include=health"
                );
    }

    @Configuration
    static class AcceptAllAuthorizationConfiguration {
        @Bean
        @Primary
        AuthorizationClient authorizationClient() {
            return (stationId, token) -> new AuthorizationResult(
                    AuthorizationOutcome.ACCEPTED, AuthorizationReasonCode.ALLOWED);
        }
    }

    private static int freePort() throws Exception {
        try (ServerSocket socket = new ServerSocket(0)) {
            return socket.getLocalPort();
        }
    }
}
