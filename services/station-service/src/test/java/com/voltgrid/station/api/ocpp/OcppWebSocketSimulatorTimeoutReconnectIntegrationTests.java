package com.voltgrid.station.api.ocpp;

import com.voltgrid.station.application.AuthorizationClient;
import com.voltgrid.station.application.AuthorizationOutcome;
import com.voltgrid.station.application.AuthorizationReasonCode;
import com.voltgrid.station.application.AuthorizationResult;
import com.voltgrid.station.application.OcppCommandSender;
import com.voltgrid.station.application.StationCommandDispatchRelay;
import com.voltgrid.station.application.StationCommandService;
import com.voltgrid.station.domain.CommandStatus;
import com.voltgrid.station.domain.StationStatus;
import com.voltgrid.station.infrastructure.persistence.jpa.ChargingStationEntity;
import com.voltgrid.station.infrastructure.persistence.jpa.ChargingStationJpaRepository;
import com.voltgrid.station.infrastructure.persistence.jpa.StationCommandDispatchRepository;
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
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Predicate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

/**
 * Live OCPP WebSocket simulator coverage for timeout → TIMED_OUT (late Accepted ignored),
 * disconnect → UNCERTAIN for PENDING, and REQUESTED reconnect/abandon cells that were
 * previously fixture-only in {@code StationCommandTimeoutReconnectIntegrationTests}.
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
    private StationCommandDispatchRelay dispatchRelay;

    @Autowired
    private StationCommandDispatchRepository dispatchRepository;

    @Autowired
    private OcppWebSocketHandler webSocketHandler;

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
        restoreLiveSenders();
        session = openSession(STATION_ID);
        assertThat(session.isOpen()).isTrue();
        // Finish initial connection recovery before any test installs its staged sender.
        String heartbeatId = UUID.randomUUID().toString();
        session.sendMessage(new TextMessage("[2,\"" + heartbeatId + "\",\"Heartbeat\",{}]"));
        awaitFrame("Heartbeat CALLRESULT " + heartbeatId,
                frame -> frame.get(0).asInt() == 3 && heartbeatId.equals(frame.get(1).asString()));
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

    @Test
    void expiredRequestedCommandIsAbandonedSoLiveReconnectDoesNotSend() throws Exception {
        forceRecoverableRequested();

        var command = commandService.requestStartTransaction(
                STATION_ID, 1, "SIM-RFID-REQ-ABANDON", "9103", "sim-req-abandon-" + UUID.randomUUID());
        assertThat(command.status()).isEqualTo(CommandStatus.REQUESTED);
        assertThat(dispatchRepository.findById(command.id()).orElseThrow().getPublishedAt()).isNull();

        expire(command.id());
        assertThat(commandService.checkTimeouts()).isGreaterThanOrEqualTo(1);
        awaitCommandStatus(command.id(), CommandStatus.TIMED_OUT);
        assertThat(dispatchRepository.findById(command.id()).orElseThrow().getPublishedAt()).isNotNull();
        assertThat(dispatchRepository.findById(command.id()).orElseThrow().getSealedPayload()).isEmpty();

        restoreLiveSenders();
        inbound.clear();
        assertThat(commandService.recoverOutstandingDispatches(STATION_ID)).isZero();
        assertThat(dispatchRelay.recoverNext()).isFalse();

        String stray = inbound.poll(500, TimeUnit.MILLISECONDS);
        if (stray != null) {
            assertThat(JSON.readTree(stray).get(2).asString()).isNotEqualTo("RequestStartTransaction");
        }
        assertThat(commands.findById(command.id()).orElseThrow().getStatus()).isEqualTo(CommandStatus.TIMED_OUT);
        assertThat(session.isOpen()).isTrue();
    }

    @Test
    void requestedCommandRecoversOnLiveReconnectBeforeTimeout() throws Exception {
        forceRecoverableRequested();

        var command = commandService.requestStartTransaction(
                STATION_ID, 1, "SIM-RFID-REQ-RECOVER", "9104", "sim-req-recover-" + UUID.randomUUID());
        assertThat(command.status()).isEqualTo(CommandStatus.REQUESTED);

        // Disconnect must leave unpublished REQUESTED recoverable (not UNCERTAIN).
        session.close();
        awaitStationConnected(false);
        assertThat(commands.findById(command.id()).orElseThrow().getStatus()).isEqualTo(CommandStatus.REQUESTED);

        // Restore the live sender BEFORE reconnect. afterConnectionEstablished auto-recovers
        // outstanding REQUESTED dispatches with the current sender; recovering under the
        // throwing stub (or a half-open socket) can false-complete to UNCERTAIN and flake CI.
        restoreLiveSenders();
        inbound.clear();
        session = openSession(STATION_ID);
        assertThat(session.isOpen()).isTrue();

        awaitCommandStatus(command.id(), CommandStatus.PENDING);
        JsonNode call = awaitCall("RequestStartTransaction");
        assertThat(call.get(1).asString()).isEqualTo(command.messageId());
        assertThat(session.isOpen()).isTrue();
    }

    @Test
    void expiryDuringAuthorizationMarksUncertainWithoutLiveCall() throws Exception {
        forceRecoverableRequested();

        var command = commandService.requestStartTransaction(
                STATION_ID, 1, "SIM-RFID-EXPIRE-AUTH", "9105", "sim-expire-auth-" + UUID.randomUUID());
        assertThat(command.status()).isEqualTo(CommandStatus.REQUESTED);

        when(authorizationClient.authorize(anyString(), anyString())).thenAnswer(invocation -> {
            expire(command.id());
            return new AuthorizationResult(AuthorizationOutcome.ACCEPTED, AuthorizationReasonCode.ALLOWED);
        });

        restoreLiveSenders();
        inbound.clear();
        AtomicInteger sends = new AtomicInteger();
        OcppCommandSender counting = new OcppCommandSender() {
            @Override
            public boolean sendCall(String stationId, String messageId, String action, String payloadJson) {
                sends.incrementAndGet();
                return webSocketHandler.sendCall(stationId, messageId, action, payloadJson);
            }

            @Override
            public boolean isStationConnected(String stationId) {
                return webSocketHandler.isStationConnected(stationId);
            }
        };
        commandService.setCommandSender(counting);
        dispatchRelay.setCommandSender(counting);

        assertThat(dispatchRelay.recoverNext()).isTrue();
        awaitCommandStatus(command.id(), CommandStatus.UNCERTAIN);
        assertThat(sends.get()).isZero();
        assertThat(commands.findById(command.id()).orElseThrow().getResponsePayload())
                .contains("expired before transmission")
                .doesNotContain("\"status\":\"Rejected\"");

        String stray = inbound.poll(500, TimeUnit.MILLISECONDS);
        if (stray != null) {
            assertThat(JSON.readTree(stray).get(2).asString()).isNotEqualTo("RequestStartTransaction");
        }
        assertThat(session.isOpen()).isTrue();
    }

    private void forceRecoverableRequested() {
        OcppCommandSender throwing = new OcppCommandSender() {
            @Override
            public boolean sendCall(String stationId, String messageId, String action, String payloadJson) {
                throw new IllegalStateException("connection dropped before the call was written");
            }

            @Override
            public boolean isStationConnected(String stationId) {
                return false;
            }
        };
        commandService.setCommandSender(throwing);
        dispatchRelay.setCommandSender(throwing);
    }

    private void restoreLiveSenders() {
        commandService.setCommandSender(webSocketHandler);
        dispatchRelay.setCommandSender(webSocketHandler);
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
        return awaitFrame("CALL " + action,
                frame -> frame.get(0).asInt() == 2 && action.equals(frame.get(2).asString()));
    }

    private JsonNode awaitFrame(String expected, Predicate<JsonNode> matches) throws Exception {
        long deadline = System.nanoTime() + Duration.ofSeconds(10).toNanos();
        List<String> seen = new ArrayList<>();
        while (System.nanoTime() < deadline) {
            String payload = inbound.poll(200, TimeUnit.MILLISECONDS);
            if (payload == null) {
                continue;
            }
            seen.add(payload);
            JsonNode frame = JSON.readTree(payload);
            if (frame.isArray() && frame.size() >= 3 && matches.test(frame)) {
                return frame;
            }
        }
        throw new AssertionError("Timed out waiting for " + expected + "; seen=" + seen);
    }


    private void awaitStationConnected(boolean expected) throws InterruptedException {
        long deadline = System.nanoTime() + Duration.ofSeconds(10).toNanos();
        while (System.nanoTime() < deadline) {
            if (webSocketHandler.isStationConnected(STATION_ID) == expected) {
                return;
            }
            Thread.sleep(50);
        }
        assertThat(webSocketHandler.isStationConnected(STATION_ID)).isEqualTo(expected);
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
