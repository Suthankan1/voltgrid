package com.voltgrid.station.api.ocpp;

import com.voltgrid.station.StationServiceApplication;
import com.voltgrid.station.application.AuthorizationClient;
import com.voltgrid.station.application.AuthorizationOutcome;
import com.voltgrid.station.application.AuthorizationReasonCode;
import com.voltgrid.station.application.AuthorizationResult;
import com.voltgrid.station.application.StationCommandDispatchRelay;
import com.voltgrid.station.application.StationCommandService;
import com.voltgrid.station.application.StationReader;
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
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.kafka.KafkaContainer;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.net.ServerSocket;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Dual-context peer-session dispatch: live OCPP socket on replica B only.
 * Replica A must defer ({@code no_local_session}) instead of UNCERTAIN-poisoning;
 * B drains the recoverable row through its real {@link OcppWebSocketHandler}.
 */
@Testcontainers
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class DualContextStationCommandDispatchPeerSessionIntegrationTests {

    private static final String STATION_ID = "STATION-DUAL-PEER-SESS-001";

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
        instanceA = startInstance("station-peer-sess-a", freePort());
        instanceB = startInstance("station-peer-sess-b", freePort());

        assertThat(instanceA.getBean(OcppWebSocketHandler.class))
                .isNotSameAs(instanceB.getBean(OcppWebSocketHandler.class));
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
    void seedOfflineStationAndWireRealHandlers() {
        instanceA.getBean(StationWriter.class)
                .save(new ChargingStation(STATION_ID, "Dual Peer Session", StationStatus.OFFLINE));

        OcppWebSocketHandler handlerA = instanceA.getBean(OcppWebSocketHandler.class);
        OcppWebSocketHandler handlerB = instanceB.getBean(OcppWebSocketHandler.class);
        instanceA.getBean(StationCommandService.class).setCommandSender(handlerA);
        instanceB.getBean(StationCommandService.class).setCommandSender(handlerB);
    }

    @Test
    void replicaWithoutLocalSessionDefersAndPeerHandlerDrainsPending() throws Exception {
        OcppWebSocketHandler handlerA = instanceA.getBean(OcppWebSocketHandler.class);
        OcppWebSocketHandler handlerB = instanceB.getBean(OcppWebSocketHandler.class);

        WebSocketSession sessionB = mockSession(STATION_ID);
        when(sessionB.isOpen()).thenReturn(true);
        handlerB.afterConnectionEstablished(sessionB);

        var online = instanceB.getBean(StationReader.class).findById(STATION_ID).orElseThrow();
        assertThat(online.status()).isEqualTo(StationStatus.ONLINE);
        assertThat(online.connectionGeneration()).isGreaterThan(0L);
        assertThat(handlerA.isStationConnected(STATION_ID)).isFalse();
        assertThat(handlerB.isStationConnected(STATION_ID)).isTrue();

        var command = instanceA.getBean(StationCommandService.class).requestStartTransaction(
                STATION_ID, 1, "RFID-PEER-SESS-1", "44001", "peer-sess-" + UUID.randomUUID());

        assertThat(command.status())
                .as("Replica A must keep REQUESTED (defer) — not UNCERTAIN")
                .isEqualTo(CommandStatus.REQUESTED);
        var deferred = instanceA.getBean(StationCommandDispatchRepository.class)
                .findById(command.id()).orElseThrow();
        assertThat(deferred.getPublishedAt()).isNull();
        assertThat(deferred.getClaimOwner()).isNull();
        assertThat(deferred.getAttempts()).isEqualTo(1);
        assertThat(deferred.getLastError()).isEqualTo("no_local_session");

        assertThat(instanceB.getBean(StationCommandDispatchRelay.class).recoverNext())
                .as("Replica B with the live socket must claim and finish the row")
                .isTrue();

        assertThat(instanceB.getBean(StationCommandJpaRepository.class)
                .findById(command.id()).orElseThrow().getStatus())
                .isEqualTo(CommandStatus.PENDING);
        assertThat(instanceB.getBean(StationCommandDispatchRepository.class)
                .findById(command.id()).orElseThrow().getPublishedAt()).isNotNull();
        verify(sessionB).sendMessage(any(TextMessage.class));
        assertThat(instanceA.getBean(StationCommandDispatchRelay.class).recoverNext()).isFalse();
    }

    private static WebSocketSession mockSession(String stationId) {
        WebSocketSession session = mock(WebSocketSession.class);
        Map<String, Object> attrs = new HashMap<>();
        attrs.put(OcppHandshakeInterceptor.STATION_ID_ATTRIBUTE, stationId);
        when(session.getAttributes()).thenReturn(attrs);
        return session;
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
