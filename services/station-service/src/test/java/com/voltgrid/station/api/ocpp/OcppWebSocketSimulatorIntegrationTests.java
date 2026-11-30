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

import java.net.URI;
import java.time.Duration;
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
 * Independent OCPP 2.0.1 WebSocket simulator against the running Station Service.
 * Exercises real transport for RequestStartTransaction / RequestStopTransaction
 * (accepted, rejected, duplicate CALLRESULT). Physical hardware remains blocked.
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
class OcppWebSocketSimulatorIntegrationTests {

    private static final String STATION_ID = "STATION-OCPP-SIM-01";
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
                STATION_ID, "OCPP Simulator Station", StationStatus.OFFLINE, null, "org_voltgrid_default", null));

        inbound.clear();
        var headers = new WebSocketHttpHeaders();
        headers.setSecWebSocketProtocol(OcppWebSocketHandler.SUBPROTOCOL);
        var client = new StandardWebSocketClient();
        session = client.execute(new TextWebSocketHandler() {
            @Override
            protected void handleTextMessage(WebSocketSession session, TextMessage message) {
                inbound.offer(message.getPayload());
            }
        }, headers, URI.create("ws://127.0.0.1:" + port + "/ocpp/" + STATION_ID)).get(10, TimeUnit.SECONDS);
        assertThat(session.isOpen()).isTrue();
        awaitCondition(() -> commandService != null && session.isOpen(), Duration.ofSeconds(2));
    }

    @AfterEach
    void disconnectSimulator() throws Exception {
        if (session != null && session.isOpen()) {
            session.close();
        }
    }

    @Test
    void requestStartAndStopOverRealWebSocketIncludingRejectAndDuplicateResult() throws Exception {
        String startKey = "sim-start-" + UUID.randomUUID();
        var start = commandService.requestStartTransaction(
                STATION_ID, 1, "SIM-RFID-1", "9001", startKey);
        assertThat(start.status()).isIn(CommandStatus.PENDING, CommandStatus.REQUESTED, CommandStatus.ACCEPTED);

        JsonNode startCall = awaitCall("RequestStartTransaction");
        String startMessageId = startCall.get(1).asString();
        assertThat(startCall.get(2).asString()).isEqualTo("RequestStartTransaction");

        // Accepted CALLRESULT through the live WebSocket.
        session.sendMessage(new TextMessage("""
                [3,"%s",{"status":"Accepted","transactionId":"sim-tx-1"}]
                """.formatted(startMessageId).trim()));
        awaitCommandStatus(start.id(), CommandStatus.ACCEPTED);

        // Duplicate CALLRESULT must remain idempotent.
        session.sendMessage(new TextMessage("""
                [3,"%s",{"status":"Accepted","transactionId":"sim-tx-1"}]
                """.formatted(startMessageId).trim()));
        awaitCommandStatus(start.id(), CommandStatus.ACCEPTED);

        String stopKey = "sim-stop-" + UUID.randomUUID();
        var stop = commandService.requestStopTransaction(STATION_ID, "sim-tx-1", stopKey);
        JsonNode stopCall = awaitCall("RequestStopTransaction");
        String stopMessageId = stopCall.get(1).asString();

        session.sendMessage(new TextMessage("""
                [3,"%s",{"status":"Rejected"}]
                """.formatted(stopMessageId).trim()));
        awaitCommandStatus(stop.id(), CommandStatus.REJECTED);

        // Out-of-order / unknown messageId must not crash the session.
        session.sendMessage(new TextMessage("""
                [3,"%s",{"status":"Accepted"}]
                """.formatted(UUID.randomUUID()).trim()));
        assertThat(session.isOpen()).isTrue();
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

    private static void awaitCondition(java.util.concurrent.Callable<Boolean> condition, Duration timeout)
            throws Exception {
        long deadline = System.nanoTime() + timeout.toNanos();
        while (System.nanoTime() < deadline) {
            if (Boolean.TRUE.equals(condition.call())) {
                return;
            }
            Thread.sleep(25);
        }
    }
}
