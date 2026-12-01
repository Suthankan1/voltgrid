package com.voltgrid.station.api.ocpp;

import com.voltgrid.station.application.AuthorizationClient;
import com.voltgrid.station.application.AuthorizationOutcome;
import com.voltgrid.station.application.AuthorizationReasonCode;
import com.voltgrid.station.application.AuthorizationResult;
import com.voltgrid.station.application.StationCommandService;
import com.voltgrid.station.domain.CommandStatus;
import com.voltgrid.station.domain.StationStatus;
import com.voltgrid.station.infrastructure.persistence.jpa.ChargingStationEntity;
import com.voltgrid.station.infrastructure.persistence.jpa.ChargingStationJpaRepository;
import com.voltgrid.station.infrastructure.persistence.jpa.StationCommandEntity;
import com.voltgrid.station.infrastructure.persistence.jpa.StationCommandJpaRepository;
import com.voltgrid.station.support.PostgresTestConfiguration;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketHttpHeaders;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.client.standard.StandardWebSocketClient;
import org.springframework.web.socket.handler.TextWebSocketHandler;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.lang.reflect.Field;
import java.net.URI;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

/**
 * Live OCPP WebSocket simulator coverage for timeout → TIMED_OUT (late Accepted ignored)
 * and disconnect → UNCERTAIN for PENDING commands. Complements fixture-only
 * {@code StationCommandTimeoutReconnectIntegrationTests}.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "voltgrid.security.require-auth=false",
        "voltgrid.ocpp.auth-required=false",
        "voltgrid.ocpp.require-secure-transport=false",
        "voltgrid.station.command-dispatch.recovery-enabled=false",
        "voltgrid.station.command-timeout.enabled=false",
        "voltgrid.kafka.outbox.relay-enabled=false"
})
@Import(PostgresTestConfiguration.class)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class OcppWebSocketSimulatorTimeoutReconnectIntegrationTests {

    private static final String STATION_ID = "STATION-OCPP-SIM-TIMEOUT-01";
    private static final JsonMapper JSON = JsonMapper.builder().build();

    @LocalServerPort
    private int port;

    @Autowired
    private StationCommandService commandService;

    @Autowired
    private ChargingStationJpaRepository stations;

    @Autowired
    private StationCommandJpaRepository commands;

    @MockitoBean
    private AuthorizationClient authorizationClient;

    private WebSocketSession session;
    private final BlockingQueue<String> inbound = new LinkedBlockingQueue<>();

    @BeforeEach
    void connectSimulator() throws Exception {
        when(authorizationClient.authorize(anyString(), anyString())).thenReturn(
                new AuthorizationResult(AuthorizationOutcome.ACCEPTED, AuthorizationReasonCode.ALLOWED));
        stations.save(new ChargingStationEntity(
                STATION_ID, "OCPP Timeout Simulator", StationStatus.OFFLINE, null, "org_voltgrid_default", null));

        inbound.clear();
        session = openSession(STATION_ID);
        assertThat(session.isOpen()).isTrue();
    }

    @AfterEach
    void disconnectSimulator() throws Exception {
        if (session != null && session.isOpen()) {
            session.close();
        }
    }

    @Test
    void pendingCommandTimesOutOverLiveWebSocketAndIgnoresLateAccepted() throws Exception {
        String startKey = "sim-timeout-" + UUID.randomUUID();
        var start = commandService.requestStartTransaction(
                STATION_ID, 1, "SIM-RFID-TIMEOUT", "9101", startKey);
        assertThat(start.status()).isIn(CommandStatus.PENDING, CommandStatus.REQUESTED, CommandStatus.ACCEPTED);

        JsonNode startCall = awaitCall("RequestStartTransaction");
        String startMessageId = startCall.get(1).asString();
        awaitCommandStatus(start.id(), CommandStatus.PENDING);

        expire(start.id());
        assertThat(commandService.checkTimeouts()).isGreaterThanOrEqualTo(1);
        awaitCommandStatus(start.id(), CommandStatus.TIMED_OUT);
        assertThat(commands.findById(start.id()).orElseThrow().getResponsePayload())
                .satisfiesAnyOf(
                        payload -> assertThat(payload).isNull(),
                        payload -> assertThat(payload).doesNotContain("Rejected"));

        session.sendMessage(new TextMessage("""
                [3,"%s",{"status":"Accepted","transactionId":"sim-late-tx"}]
                """.formatted(startMessageId).trim()));
        awaitCommandStatus(start.id(), CommandStatus.TIMED_OUT);
        assertThat(session.isOpen()).isTrue();
    }

    @Test
    void disconnectMarksPendingCommandUncertainOverLiveWebSocket() throws Exception {
        String startKey = "sim-uncertain-" + UUID.randomUUID();
        var start = commandService.requestStartTransaction(
                STATION_ID, 1, "SIM-RFID-UNCERTAIN", "9102", startKey);
        JsonNode startCall = awaitCall("RequestStartTransaction");
        assertThat(startCall.get(2).asString()).isEqualTo("RequestStartTransaction");
        awaitCommandStatus(start.id(), CommandStatus.PENDING);

        session.close();
        awaitCommandStatus(start.id(), CommandStatus.UNCERTAIN);

        // Reconnect and ensure late CALLRESULT for the old messageId does not revive UNCERTAIN.
        session = openSession(STATION_ID);
        session.sendMessage(new TextMessage("""
                [3,"%s",{"status":"Accepted","transactionId":"sim-stale-tx"}]
                """.formatted(start.messageId()).trim()));
        awaitCommandStatus(start.id(), CommandStatus.UNCERTAIN);
    }

    private WebSocketSession openSession(String stationId) throws Exception {
        var headers = new WebSocketHttpHeaders();
        headers.setSecWebSocketProtocol(OcppWebSocketHandler.SUBPROTOCOL);
        var client = new StandardWebSocketClient();
        return client.execute(new TextWebSocketHandler() {
            @Override
            protected void handleTextMessage(WebSocketSession session, TextMessage message) {
                inbound.offer(message.getPayload());
            }
        }, headers, URI.create("ws://127.0.0.1:" + port + "/ocpp/" + stationId)).get(10, TimeUnit.SECONDS);
    }

    private JsonNode awaitCall(String action) throws Exception {
        long deadline = System.nanoTime() + Duration.ofSeconds(10).toNanos();
        List<String> seen = new ArrayList<>();
        while (System.nanoTime() < deadline) {
            String payload = inbound.poll(200, TimeUnit.MILLISECONDS);
            if (payload == null) {
                continue;
            }
            seen.add(payload);
            JsonNode frame = JSON.readTree(payload);
            if (frame.isArray() && frame.size() >= 3
                    && frame.get(0).asInt() == 2
                    && action.equals(frame.get(2).asString())) {
                return frame;
            }
        }
        throw new AssertionError("Timed out waiting for CALL " + action + "; seen=" + seen);
    }

    private void awaitCommandStatus(UUID commandId, CommandStatus expected) throws InterruptedException {
        long deadline = System.nanoTime() + Duration.ofSeconds(10).toNanos();
        while (System.nanoTime() < deadline) {
            var entity = commands.findById(commandId).orElseThrow();
            if (entity.getStatus() == expected) {
                return;
            }
            Thread.sleep(50);
        }
        assertThat(commands.findById(commandId).orElseThrow().getStatus()).isEqualTo(expected);
    }

    private void expire(UUID commandId) {
        StationCommandEntity entity = commands.findById(commandId).orElseThrow();
        try {
            Field expiresAt = StationCommandEntity.class.getDeclaredField("expiresAt");
            expiresAt.setAccessible(true);
            expiresAt.set(entity, Instant.now().minusSeconds(5));
            commands.saveAndFlush(entity);
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException(exception);
        }
    }
}
