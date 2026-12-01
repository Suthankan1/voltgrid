package com.voltgrid.station.api.ocpp;

import com.voltgrid.station.StationServiceApplication;
import com.voltgrid.station.application.AuthorizationClient;
import com.voltgrid.station.application.AuthorizationOutcome;
import com.voltgrid.station.application.AuthorizationReasonCode;
import com.voltgrid.station.application.AuthorizationResult;
import com.voltgrid.station.application.OcppCommandSender;
import com.voltgrid.station.application.StationCommandDispatchRelay;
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
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Dual-context multi-process relay ownership: two independent Spring contexts
 * share durable PostgreSQL and compete on {@code recoverNext}/{@code dispatch}.
 */
@Testcontainers
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class DualContextStationCommandDispatchOwnershipIntegrationTests {

    private static final String STATION_ID = "STATION-DUAL-OWN-001";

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
    void startIndependentInstances() throws Exception {
        instanceA = startInstance("station-own-a", freePort());
        instanceB = startInstance("station-own-b", freePort());
        assertThat(instanceA.getBean(StationCommandDispatchRelay.class))
                .isNotSameAs(instanceB.getBean(StationCommandDispatchRelay.class));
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
    void seedStation() {
        sendAttempts.set(0);
        outbound.clear();
        instanceA.getBean(StationWriter.class)
                .save(new ChargingStation(STATION_ID, "Dual Ownership", StationStatus.ONLINE));
    }

    @Test
    void concurrentRecoverNextAcrossContextsSendsOnce() throws Exception {
        StationCommandService commandsA = instanceA.getBean(StationCommandService.class);
        commandsA.setCommandSender(throwingSender());

        var command = commandsA.requestStartTransaction(
                STATION_ID, 1, "RFID-OWN-1", "43001", "own-once-" + UUID.randomUUID());
        assertThat(command.status()).isEqualTo(CommandStatus.REQUESTED);
        assertThat(instanceA.getBean(StationCommandDispatchRepository.class)
                .findById(command.id()).orElseThrow().getPublishedAt()).isNull();

        sendAttempts.set(0);
        outbound.clear();
        OcppCommandSender tracking = trackingSender();
        instanceA.getBean(StationCommandDispatchRelay.class).setCommandSender(tracking);
        instanceB.getBean(StationCommandDispatchRelay.class).setCommandSender(tracking);

        CountDownLatch start = new CountDownLatch(1);
        try (var executor = Executors.newFixedThreadPool(2)) {
            Future<Boolean> first = executor.submit(() -> {
                start.await();
                return instanceA.getBean(StationCommandDispatchRelay.class).recoverNext();
            });
            Future<Boolean> second = executor.submit(() -> {
                start.await();
                return instanceB.getBean(StationCommandDispatchRelay.class).recoverNext();
            });
            start.countDown();
            boolean a = first.get(20, TimeUnit.SECONDS);
            boolean b = second.get(20, TimeUnit.SECONDS);
            assertThat(a || b).isTrue();
            assertThat(a && b)
                    .as("Only one context may claim and finish the recoverable row")
                    .isFalse();
        }

        assertThat(sendAttempts.get()).isEqualTo(1);
        assertThat(outbound).containsExactly(command.messageId());
        assertThat(instanceB.getBean(StationCommandJpaRepository.class)
                .findById(command.id()).orElseThrow().getStatus())
                .isEqualTo(CommandStatus.PENDING);
        assertThat(instanceA.getBean(StationCommandDispatchRepository.class)
                .findById(command.id()).orElseThrow().getPublishedAt()).isNotNull();
        assertThat(instanceB.getBean(StationCommandDispatchRelay.class).recoverNext()).isFalse();
        assertThat(sendAttempts.get()).isEqualTo(1);
    }

    @Test
    void activeClaimOnPeerBlocksConcurrentDispatch() throws Exception {
        StationCommandService commandsA = instanceA.getBean(StationCommandService.class);
        commandsA.setCommandSender(throwingSender());

        var command = commandsA.requestStartTransaction(
                STATION_ID, 2, "RFID-OWN-2", "43002", "own-lease-" + UUID.randomUUID());
        assertThat(command.status()).isEqualTo(CommandStatus.REQUESTED);

        CountDownLatch claimed = new CountDownLatch(1);
        CountDownLatch release = new CountDownLatch(1);
        AtomicInteger midflightSends = new AtomicInteger();

        OcppCommandSender holding = new OcppCommandSender() {
            @Override
            public boolean sendCall(String stationId, String messageId, String action, String payloadJson) {
                midflightSends.incrementAndGet();
                outbound.add(messageId);
                claimed.countDown();
                try {
                    assertThat(release.await(15, TimeUnit.SECONDS)).isTrue();
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                    return false;
                }
                return true;
            }

            @Override
            public boolean isStationConnected(String stationId) {
                return true;
            }
        };
        instanceA.getBean(StationCommandDispatchRelay.class).setCommandSender(holding);
        instanceB.getBean(StationCommandDispatchRelay.class).setCommandSender(trackingSender());

        try (var executor = Executors.newFixedThreadPool(2)) {
            Future<?> hold = executor.submit(() ->
                    instanceA.getBean(StationCommandDispatchRelay.class).dispatch(command.id()));
            assertThat(claimed.await(15, TimeUnit.SECONDS)).isTrue();

            boolean peerClaimed = instanceB.getBean(StationCommandDispatchRelay.class).recoverNext();
            assertThat(peerClaimed)
                    .as("Peer must not steal an active in-lease claim")
                    .isFalse();
            assertThat(sendAttempts.get()).isZero();

            release.countDown();
            hold.get(20, TimeUnit.SECONDS);
        }

        assertThat(midflightSends.get()).isEqualTo(1);
        assertThat(instanceB.getBean(StationCommandJpaRepository.class)
                .findById(command.id()).orElseThrow().getStatus())
                .isEqualTo(CommandStatus.PENDING);
        assertThat(instanceB.getBean(StationCommandDispatchRelay.class).recoverNext()).isFalse();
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

    private static ConfigurableApplicationContext startInstance(String applicationName, int port) {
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
                        "--voltgrid.station.command-dispatch.recovery-enabled=false",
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
