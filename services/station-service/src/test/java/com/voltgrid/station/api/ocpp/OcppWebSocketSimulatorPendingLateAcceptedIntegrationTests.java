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
 * Live WS residual: PENDING → Accepted (not charging), then late/duplicate Accepted
 * and late CALL_ERROR ignored; stale Accepted for a prior TIMED_OUT command must not
 * disturb a new PENDING command. Complements timeout/UNCERTAIN late-Accepted cells
 * and #314 auth-revoke late-Accepted ignore.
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
class OcppWebSocketSimulatorPendingLateAcceptedIntegrationTests {

    private static final String STATION_ID = "STATION-OCPP-SIM-PENDING-LATE-01";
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
                STATION_ID, "PENDING Late Accepted Simulator", StationStatus.OFFLINE, null,
                "org_voltgrid_default", null));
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
    void acceptedWhilePendingBecomesAcceptedWithoutObservation() throws Exception {
        var start = commandService.requestStartTransaction(
                STATION_ID, 1, "SIM-RFID-PENDING-OK", "9301", "pending-ok-" + UUID.randomUUID());
        JsonNode call = awaitCall("RequestStartTransaction");
        String messageId = call.get(1).asString();
        awaitCommandStatus(start.id(), CommandStatus.PENDING);

        session.sendMessage(new TextMessage("""
                [3,"%s",{"status":"Accepted","transactionId":"sim-pending-tx-1"}]
                """.formatted(messageId).trim()));
        awaitCommandStatus(start.id(), CommandStatus.ACCEPTED);

        StationCommandEntity accepted = commands.findById(start.id()).orElseThrow();
        assertThat(accepted.getObservedAt()).isNull();
        assertThat(accepted.getTransactionId()).isEqualTo("sim-pending-tx-1");
        assertThat(session.isOpen()).isTrue();
    }

    @Test
    void duplicateLateAcceptedAfterAcceptedIsIgnoredOverLiveWebSocket() throws Exception {
        var start = commandService.requestStartTransaction(
                STATION_ID, 1, "SIM-RFID-DUP-LATE", "9302", "pending-dup-" + UUID.randomUUID());
        JsonNode call = awaitCall("RequestStartTransaction");
        String messageId = call.get(1).asString();
        awaitCommandStatus(start.id(), CommandStatus.PENDING);

        session.sendMessage(new TextMessage("""
                [3,"%s",{"status":"Accepted","transactionId":"sim-dup-tx"}]
                """.formatted(messageId).trim()));
        awaitCommandStatus(start.id(), CommandStatus.ACCEPTED);

        session.sendMessage(new TextMessage("""
                [3,"%s",{"status":"Accepted","transactionId":"sim-dup-tx-2"}]
                """.formatted(messageId).trim()));
        awaitCommandStatus(start.id(), CommandStatus.ACCEPTED);

        StationCommandEntity entity = commands.findById(start.id()).orElseThrow();
        assertThat(entity.getObservedAt()).isNull();
        // First Accepted wins; duplicate must not rewrite transactionId or observe.
        assertThat(entity.getTransactionId()).isEqualTo("sim-dup-tx");
        assertThat(session.isOpen()).isTrue();
    }

    @Test
    void lateCallErrorAfterAcceptedIsIgnoredOverLiveWebSocket() throws Exception {
        var start = commandService.requestStartTransaction(
                STATION_ID, 1, "SIM-RFID-LATE-ERROR", "9303", "pending-err-" + UUID.randomUUID());
        JsonNode call = awaitCall("RequestStartTransaction");
        String messageId = call.get(1).asString();
        awaitCommandStatus(start.id(), CommandStatus.PENDING);

        session.sendMessage(new TextMessage("""
                [3,"%s",{"status":"Accepted","transactionId":"sim-err-tx"}]
                """.formatted(messageId).trim()));
        awaitCommandStatus(start.id(), CommandStatus.ACCEPTED);

        session.sendMessage(new TextMessage("""
                [4,"%s","InternalError","late error after Accepted",{}]
                """.formatted(messageId).trim()));
        awaitCommandStatus(start.id(), CommandStatus.ACCEPTED);
        assertThat(commands.findById(start.id()).orElseThrow().getObservedAt()).isNull();
        assertThat(session.isOpen()).isTrue();
    }

    @Test
    void staleAcceptedForTimedOutCommandDoesNotDisturbNewPending() throws Exception {
        var first = commandService.requestStartTransaction(
                STATION_ID, 1, "SIM-RFID-STALE-1", "9304", "pending-stale-1-" + UUID.randomUUID());
        JsonNode firstCall = awaitCall("RequestStartTransaction");
        String staleMessageId = firstCall.get(1).asString();
        awaitCommandStatus(first.id(), CommandStatus.PENDING);

        expire(first.id());
        assertThat(commandService.checkTimeouts()).isGreaterThanOrEqualTo(1);
        awaitCommandStatus(first.id(), CommandStatus.TIMED_OUT);

        var second = commandService.requestStartTransaction(
                STATION_ID, 1, "SIM-RFID-STALE-2", "9305", "pending-stale-2-" + UUID.randomUUID());
        JsonNode secondCall = awaitCall("RequestStartTransaction");
        String liveMessageId = secondCall.get(1).asString();
        awaitCommandStatus(second.id(), CommandStatus.PENDING);
        assertThat(liveMessageId).isNotEqualTo(staleMessageId);

        // Stale Accepted for the TIMED_OUT command must be ignored.
        session.sendMessage(new TextMessage("""
                [3,"%s",{"status":"Accepted","transactionId":"sim-stale-tx"}]
                """.formatted(staleMessageId).trim()));
        awaitCommandStatus(first.id(), CommandStatus.TIMED_OUT);
        awaitCommandStatus(second.id(), CommandStatus.PENDING);

        // Live Accepted still applies to the new PENDING command.
        session.sendMessage(new TextMessage("""
                [3,"%s",{"status":"Accepted","transactionId":"sim-live-tx"}]
                """.formatted(liveMessageId).trim()));
        awaitCommandStatus(second.id(), CommandStatus.ACCEPTED);
        assertThat(commands.findById(second.id()).orElseThrow().getObservedAt()).isNull();
        assertThat(commands.findById(first.id()).orElseThrow().getStatus()).isEqualTo(CommandStatus.TIMED_OUT);
        assertThat(session.isOpen()).isTrue();
    }

    private WebSocketSession openSession(String stationId) throws Exception {
        var headers = new WebSocketHttpHeaders();
        headers.setSecWebSocketProtocol(OcppWebSocketHandler.SUBPROTOCOL);
        return new StandardWebSocketClient().execute(new TextWebSocketHandler() {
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
