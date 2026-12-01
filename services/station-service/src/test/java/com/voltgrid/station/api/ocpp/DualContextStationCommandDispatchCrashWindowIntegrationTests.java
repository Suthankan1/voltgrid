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
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Dual-context evidence for the VG-208 crash window between command-state and
 * dispatch-row updates. Two independent Spring contexts share durable PostgreSQL.
 */
@Testcontainers
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class DualContextStationCommandDispatchCrashWindowIntegrationTests {

    private static final String STATION_ID = "STATION-DUAL-CRASH-001";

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
        instanceA = startInstance("station-crash-a", freePort());
        instanceB = startInstance("station-crash-b", freePort());
        assertThat(instanceA).isNotSameAs(instanceB);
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
    void seedStationAndSenders() {
        sendAttempts.set(0);
        outbound.clear();
        instanceA.getBean(StationWriter.class)
                .save(new ChargingStation(STATION_ID, "Dual Crash Window", StationStatus.ONLINE));
        OcppCommandSender tracking = trackingSender(true);
        instanceA.getBean(StationCommandService.class).setCommandSender(tracking);
        instanceB.getBean(StationCommandService.class).setCommandSender(tracking);
        instanceA.getBean(StationCommandDispatchRelay.class).setCommandSender(tracking);
        instanceB.getBean(StationCommandDispatchRelay.class).setCommandSender(tracking);
    }

    @Test
    void successfulDispatchLeavesCommandAndDispatchConsistentForPeer() {
        StationCommandService commandsA = instanceA.getBean(StationCommandService.class);
        var command = commandsA.requestStartTransaction(
                STATION_ID, 1, "RFID-CRASH-OK", "42001", "crash-ok-" + UUID.randomUUID());

        assertThat(command.status()).isEqualTo(CommandStatus.PENDING);
        assertThat(sendAttempts.get()).isEqualTo(1);

        var peerCommand = instanceB.getBean(StationCommandJpaRepository.class)
                .findById(command.id()).orElseThrow();
        var peerDispatch = instanceB.getBean(StationCommandDispatchRepository.class)
                .findById(command.id()).orElseThrow();

        assertThat(peerCommand.getStatus()).isEqualTo(CommandStatus.PENDING);
        assertThat(peerDispatch.getPublishedAt())
                .as("Peer must never observe PENDING with an unpublished dispatch after atomic complete")
                .isNotNull();
        assertThat(peerDispatch.getClaimOwner()).isNull();
        assertThat(instanceB.getBean(StationCommandDispatchRelay.class).recoverNext()).isFalse();
        assertThat(sendAttempts.get()).isEqualTo(1);
    }

    @Test
    void peerAbandonsHistoricalCrashOrphanWithoutResending() {
        StationCommandService commandsA = instanceA.getBean(StationCommandService.class);
        // Throw before the write so the command stays REQUESTED (recoverable), matching
        // StationCommandDispatchRecoveryIntegrationTests. A false sendCall result is UNCERTAIN.
        OcppCommandSender crashBeforeWrite = new OcppCommandSender() {
            @Override
            public boolean sendCall(String stationId, String messageId, String action, String payloadJson) {
                sendAttempts.incrementAndGet();
                throw new IllegalStateException("connection dropped before the call was written");
            }

            @Override
            public boolean isStationConnected(String stationId) {
                return false;
            }
        };
        commandsA.setCommandSender(crashBeforeWrite);
        instanceA.getBean(StationCommandDispatchRelay.class).setCommandSender(crashBeforeWrite);

        var command = commandsA.requestStartTransaction(
                STATION_ID, 2, "RFID-CRASH-ORPHAN", "42002", "crash-orphan-" + UUID.randomUUID());
        assertThat(command.status()).isEqualTo(CommandStatus.REQUESTED);

        // Simulate the pre-fix crash window: command advanced, dispatch still claimable.
        var commands = instanceA.getBean(StationCommandJpaRepository.class);
        var dispatches = instanceA.getBean(StationCommandDispatchRepository.class);
        var entity = commands.findById(command.id()).orElseThrow();
        entity.setStatus(CommandStatus.PENDING);
        commands.saveAndFlush(entity);
        var dispatch = dispatches.findById(command.id()).orElseThrow();
        dispatch.setClaimOwner("crashed-owner");
        dispatch.setClaimedAt(Instant.now().minus(Duration.ofMinutes(5)));
        dispatch.setPublishedAt(null);
        dispatches.saveAndFlush(dispatch);

        sendAttempts.set(0);
        outbound.clear();
        OcppCommandSender tracking = trackingSender(true);
        instanceB.getBean(StationCommandService.class).setCommandSender(tracking);
        instanceB.getBean(StationCommandDispatchRelay.class).setCommandSender(tracking);

        assertThat(instanceB.getBean(StationCommandDispatchRelay.class).recoverNext())
                .as("Peer recovery should consume the orphaned row without a wire send")
                .isFalse();

        var cleaned = instanceB.getBean(StationCommandDispatchRepository.class)
                .findById(command.id()).orElseThrow();
        assertThat(cleaned.getPublishedAt()).isNotNull();
        assertThat(cleaned.getClaimOwner()).isNull();
        assertThat(instanceB.getBean(StationCommandJpaRepository.class)
                .findById(command.id()).orElseThrow().getStatus())
                .isEqualTo(CommandStatus.PENDING);
        assertThat(sendAttempts.get()).isZero();
        assertThat(outbound).isEmpty();
    }

    private OcppCommandSender trackingSender(boolean succeed) {
        return new OcppCommandSender() {
            @Override
            public boolean sendCall(String stationId, String messageId, String action, String payloadJson) {
                sendAttempts.incrementAndGet();
                outbound.add(messageId);
                return succeed;
            }

            @Override
            public boolean isStationConnected(String stationId) {
                return succeed;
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
