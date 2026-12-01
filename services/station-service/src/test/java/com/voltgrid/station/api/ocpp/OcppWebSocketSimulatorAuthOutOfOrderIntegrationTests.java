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
 * Live OCPP WebSocket cells excluded from dossier 08: AuthorizationClient reject
 * before wire send, and late Accepted after Rejected CALLRESULT (out-of-order).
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
class OcppWebSocketSimulatorAuthOutOfOrderIntegrationTests {

    private static final String STATION_ID = "STATION-OCPP-SIM-AUTH-OOO-01";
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
                STATION_ID, "OCPP Auth/OOO Simulator", StationStatus.OFFLINE, null, "org_voltgrid_default", null));

        inbound.clear();
        var headers = new WebSocketHttpHeaders();
        headers.setSecWebSocketProtocol(OcppWebSocketHandler.SUBPROTOCOL);
        session = new StandardWebSocketClient().execute(new TextWebSocketHandler() {
            @Override
            protected void handleTextMessage(WebSocketSession session, TextMessage message) {
                inbound.offer(message.getPayload());
            }
        }, headers, URI.create("ws://127.0.0.1:" + port + "/ocpp/" + STATION_ID)).get(10, TimeUnit.SECONDS);
        assertThat(session.isOpen()).isTrue();
    }

    @AfterEach
    void disconnectSimulator() throws Exception {
        if (session != null && session.isOpen()) {
            session.close();
        }
    }

    @Test
    void authorizationRejectPreventsOutboundCallOverLiveWebSocket() throws Exception {
        when(authorizationClient.authorize(anyString(), anyString())).thenReturn(
                new AuthorizationResult(AuthorizationOutcome.REJECTED, AuthorizationReasonCode.UNKNOWN_TOKEN));

        var start = commandService.requestStartTransaction(
                STATION_ID, 1, "SIM-RFID-AUTH-REJECT", "9201", "sim-auth-reject-" + UUID.randomUUID());

        assertThat(start.status()).isEqualTo(CommandStatus.REJECTED);
        assertThat(start.responsePayload()).contains("UNKNOWN_TOKEN");
        assertThat(inbound.poll(1, TimeUnit.SECONDS)).isNull();
        assertThat(session.isOpen()).isTrue();
    }

    @Test
    void lateAcceptedAfterRejectedCallResultIsIgnoredOverLiveWebSocket() throws Exception {
        when(authorizationClient.authorize(anyString(), anyString())).thenReturn(
                new AuthorizationResult(AuthorizationOutcome.ACCEPTED, AuthorizationReasonCode.ALLOWED));

        var start = commandService.requestStartTransaction(
                STATION_ID, 1, "SIM-RFID-OOO", "9202", "sim-ooo-late-" + UUID.randomUUID());
        JsonNode startCall = awaitCall("RequestStartTransaction");
        String startMessageId = startCall.get(1).asString();

        session.sendMessage(new TextMessage("""
                [3,"%s",{"status":"Rejected"}]
                """.formatted(startMessageId).trim()));
        awaitCommandStatus(start.id(), CommandStatus.REJECTED);

        session.sendMessage(new TextMessage("""
                [3,"%s",{"status":"Accepted","transactionId":"sim-tx-late"}]
                """.formatted(startMessageId).trim()));
        awaitCommandStatus(start.id(), CommandStatus.REJECTED);
        assertThat(commands.findById(start.id()).orElseThrow().getStatus()).isEqualTo(CommandStatus.REJECTED);
        assertThat(session.isOpen()).isTrue();
    }

    @Test
    void outOfOrderEndedBeforeStartedTransactionEventKeepsSessionOpen() throws Exception {
        session.sendMessage(new TextMessage("""
                [2,"tx-ooo-ended","TransactionEvent",{
                  "eventType":"Ended",
                  "timestamp":"2026-12-01T10:00:00Z",
                  "triggerReason":"EVDeparted",
                  "seqNo":1,
                  "transactionInfo":{"transactionId":"sim-ooo-tx-1","chargingState":"Idle","stoppedReason":"EVDisconnected"},
                  "evse":{"id":1,"connectorId":1}
                }]
                """.replace("\n", "").trim()));

        String response = inbound.poll(5, TimeUnit.SECONDS);
        assertThat(response).isNotNull();
        JsonNode frame = JSON.readTree(response);
        assertThat(frame.isArray()).isTrue();
        assertThat(frame.get(0).asInt()).isIn(3, 4);
        assertThat(frame.get(1).asString()).isEqualTo("tx-ooo-ended");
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
}
