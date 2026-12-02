package com.voltgrid.station.api.ocpp;

import com.voltgrid.station.StationServiceApplication;
import com.voltgrid.station.application.StationCommandService;
import com.voltgrid.station.application.StationConnectivityService;
import com.voltgrid.station.application.StationReader;
import com.voltgrid.station.application.StationWriter;
import com.voltgrid.station.domain.ChargingStation;
import com.voltgrid.station.domain.StationStatus;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.kafka.KafkaContainer;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.net.ServerSocket;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Independent dual-context Station Service connection-generation fencing.
 * Two Spring application contexts share durable PostgreSQL with distinct
 * connection pools and distinct {@link OcppWebSocketHandler} session maps —
 * not two handlers constructed inside one {@code @SpringBootTest} JVM.
 */
@Testcontainers
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class DualContextStationConnectionFencingIntegrationTests {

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
        instanceA = startInstance("station-fence-a", freePort());
        instanceB = startInstance("station-fence-b", freePort());

        assertThat(instanceA).isNotSameAs(instanceB);
        assertThat(instanceA.getBean(OcppWebSocketHandler.class))
                .isNotSameAs(instanceB.getBean(OcppWebSocketHandler.class));
        assertThat(instanceA.getBean(StationConnectivityService.class))
                .isNotSameAs(instanceB.getBean(StationConnectivityService.class));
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
    void seedStations() {
        StationWriter writer = instanceA.getBean(StationWriter.class);
        writer.save(new ChargingStation("STATION-DUAL-FENCE-001", "Dual Fence 1", StationStatus.OFFLINE));
        writer.save(new ChargingStation("STATION-DUAL-FENCE-002", "Dual Fence 2", StationStatus.OFFLINE));
    }

    @Test
    void staleDisconnectOnPeerContextIsFencedAfterReconnect() throws Exception {
        String stationId = "STATION-DUAL-FENCE-001";
        OcppWebSocketHandler handlerA = instanceA.getBean(OcppWebSocketHandler.class);
        OcppWebSocketHandler handlerB = instanceB.getBean(OcppWebSocketHandler.class);
        StationCommandService commandsA = mock(StationCommandService.class);
        StationCommandService commandsB = mock(StationCommandService.class);
        handlerA.setCommandService(commandsA);
        handlerB.setCommandService(commandsB);

        WebSocketSession sessionA = mockSession(stationId);
        handlerA.afterConnectionEstablished(sessionA);

        var afterA = instanceA.getBean(StationReader.class).findById(stationId).orElseThrow();
        assertThat(afterA.status()).isEqualTo(StationStatus.ONLINE);
        long gen1 = afterA.connectionGeneration();
        long seq1 = afterA.statusSequenceNumber();
        assertThat(gen1).isGreaterThan(0L);
        assertThat(sessionA.getAttributes().get(OcppWebSocketHandler.CONNECTION_GENERATION_ATTRIBUTE))
                .isEqualTo(gen1);

        WebSocketSession sessionB = mockSession(stationId);
        handlerB.afterConnectionEstablished(sessionB);

        var afterB = instanceB.getBean(StationReader.class).findById(stationId).orElseThrow();
        assertThat(afterB.status()).isEqualTo(StationStatus.ONLINE);
        long gen2 = afterB.connectionGeneration();
        assertThat(gen2).isGreaterThan(gen1);
        assertThat(sessionB.getAttributes().get(OcppWebSocketHandler.CONNECTION_GENERATION_ATTRIBUTE))
                .isEqualTo(gen2);

        handlerA.afterConnectionClosed(sessionA, CloseStatus.NORMAL);
        verify(commandsA, never()).handleStationDisconnect(stationId);

        var afterStale = instanceA.getBean(StationReader.class).findById(stationId).orElseThrow();
        assertThat(afterStale.status())
                .as("Station must remain ONLINE when peer context tears down a superseded session")
                .isEqualTo(StationStatus.ONLINE);
        assertThat(afterStale.connectionGeneration()).isEqualTo(gen2);

        handlerB.afterConnectionClosed(sessionB, CloseStatus.NORMAL);
        verify(commandsB).handleStationDisconnect(stationId);

        var afterActive = instanceB.getBean(StationReader.class).findById(stationId).orElseThrow();
        assertThat(afterActive.status()).isEqualTo(StationStatus.OFFLINE);
        assertThat(afterActive.statusSequenceNumber()).isGreaterThan(seq1);
    }

    @Test
    void staleFrameOnPeerContextTerminatesSupersededSession() throws Exception {
        String stationId = "STATION-DUAL-FENCE-002";
        OcppWebSocketHandler handlerA = instanceA.getBean(OcppWebSocketHandler.class);
        OcppWebSocketHandler handlerB = instanceB.getBean(OcppWebSocketHandler.class);

        WebSocketSession sessionA = mockSession(stationId);
        handlerA.afterConnectionEstablished(sessionA);

        WebSocketSession sessionB = mockSession(stationId);
        handlerB.afterConnectionEstablished(sessionB);

        handlerA.handleTextMessage(sessionA, new TextMessage("[2, \"msg1\", \"Heartbeat\", {}]"));

        verify(sessionA).close(CloseStatus.POLICY_VIOLATION.withReason("Superseded by newer connection generation"));
    }

    @Test
    void concurrentRegisterConnectionAcrossContextsYieldsDistinctGenerations() throws Exception {
        String stationId = "STATION-DUAL-FENCE-001";
        StationConnectivityService connectivityA = instanceA.getBean(StationConnectivityService.class);
        StationConnectivityService connectivityB = instanceB.getBean(StationConnectivityService.class);
        var start = new CountDownLatch(1);

        try (var executor = Executors.newFixedThreadPool(2)) {
            var first = executor.submit(() -> {
                start.await();
                return connectivityA.registerConnection(stationId, java.time.Instant.now());
            });
            var second = executor.submit(() -> {
                start.await();
                return connectivityB.registerConnection(stationId, java.time.Instant.now());
            });

            start.countDown();
            long firstGeneration = first.get(10, TimeUnit.SECONDS);
            long secondGeneration = second.get(10, TimeUnit.SECONDS);
            assertThat(firstGeneration).isNotEqualTo(secondGeneration);
            assertThat(instanceA.getBean(StationReader.class).findById(stationId).orElseThrow()
                    .connectionGeneration())
                    .isEqualTo(Math.max(firstGeneration, secondGeneration));
        }
    }

    @Test
    void sendCallOnPeerContextFailsWhenGenerationSuperseded() throws Exception {
        String stationId = "STATION-DUAL-FENCE-002";
        OcppWebSocketHandler handlerA = instanceA.getBean(OcppWebSocketHandler.class);
        OcppWebSocketHandler handlerB = instanceB.getBean(OcppWebSocketHandler.class);

        WebSocketSession sessionA = mockSession(stationId);
        when(sessionA.isOpen()).thenReturn(true);
        handlerA.afterConnectionEstablished(sessionA);

        WebSocketSession sessionB = mockSession(stationId);
        when(sessionB.isOpen()).thenReturn(true);
        handlerB.afterConnectionEstablished(sessionB);

        assertThat(handlerA.sendCall(stationId, "m1", "RequestStartTransaction", "{}")).isFalse();
        assertThat(handlerB.sendCall(stationId, "m2", "RequestStartTransaction", "{}")).isTrue();
    }

    @Test
    void generationCheckToFrameProcessToctouRejectsStaleHeartbeatWithoutDurableSideEffect() throws Exception {
        String stationId = "STATION-DUAL-FENCE-001";
        OcppWebSocketHandler handlerA = instanceA.getBean(OcppWebSocketHandler.class);
        OcppWebSocketHandler handlerB = instanceB.getBean(OcppWebSocketHandler.class);
        StationReader reader = instanceA.getBean(StationReader.class);

        WebSocketSession sessionA = mockSession(stationId);
        handlerA.afterConnectionEstablished(sessionA);

        var afterA = reader.findById(stationId).orElseThrow();
        long gen1 = afterA.connectionGeneration();

        var enteredWindow = new CountDownLatch(1);
        var peerRegistered = new CountDownLatch(1);
        var lastSeenAfterPeer = new Instant[1];
        var generationAfterPeer = new long[1];
        handlerA.setAfterGenerationCheckHook(() -> {
            enteredWindow.countDown();
            try {
                assertThat(peerRegistered.await(10, TimeUnit.SECONDS)).isTrue();
            } catch (InterruptedException interrupted) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException(interrupted);
            }
        });

        try (var executor = Executors.newSingleThreadExecutor()) {
            var peer = executor.submit(() -> {
                assertThat(enteredWindow.await(10, TimeUnit.SECONDS)).isTrue();
                WebSocketSession sessionB = mockSession(stationId);
                handlerB.afterConnectionEstablished(sessionB);
                var afterPeer = reader.findById(stationId).orElseThrow();
                lastSeenAfterPeer[0] = afterPeer.lastSeenAt();
                generationAfterPeer[0] = afterPeer.connectionGeneration();
                peerRegistered.countDown();
                return null;
            });

            handlerA.handleTextMessage(sessionA, new TextMessage("[2, \"toctou-1\", \"Heartbeat\", {}]"));
            peer.get(15, TimeUnit.SECONDS);
        } finally {
            handlerA.setAfterGenerationCheckHook(null);
        }

        verify(sessionA).close(CloseStatus.POLICY_VIOLATION.withReason("Superseded by newer connection generation"));

        var afterStale = reader.findById(stationId).orElseThrow();
        assertThat(generationAfterPeer[0]).isGreaterThan(gen1);
        assertThat(afterStale.connectionGeneration()).isEqualTo(generationAfterPeer[0]);
        assertThat(afterStale.lastSeenAt())
                .as("Superseded heartbeat must not mutate lastSeenAt after peer reconnect")
                .isEqualTo(lastSeenAfterPeer[0]);
    }

    private static WebSocketSession mockSession(String stationId) {
        WebSocketSession session = mock(WebSocketSession.class);
        Map<String, Object> attrs = new HashMap<>();
        attrs.put(OcppHandshakeInterceptor.STATION_ID_ATTRIBUTE, stationId);
        when(session.getAttributes()).thenReturn(attrs);
        return session;
    }

    private static ConfigurableApplicationContext startInstance(String applicationName, int port) {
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

    private static int freePort() throws Exception {
        try (ServerSocket socket = new ServerSocket(0)) {
            return socket.getLocalPort();
        }
    }
}
