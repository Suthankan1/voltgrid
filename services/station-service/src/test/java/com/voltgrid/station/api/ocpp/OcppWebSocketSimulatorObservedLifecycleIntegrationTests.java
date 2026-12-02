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
import java.util.UUID;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

/**
 * Live OCPP WebSocket: Accepted CALLRESULT is acknowledgement only (not charging);
 * matching TransactionEvent (Started via remoteStartId / Ended via transactionId)
 * advances the command to OBSERVED.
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
class OcppWebSocketSimulatorObservedLifecycleIntegrationTests {

    private static final String STATION_ID = "STATION-OCPP-SIM-OBSERVED-01";
    private static final JsonMapper JSON = JsonMapper.builder().build();

    @LocalServerPort
    private int port;

    @Autowired
    private StationCommandService commandService;

    @Autowired
    private ChargingStationJpaRepository stations;

    @MockitoBean
    private AuthorizationClient authorizationClient;

    private WebSocketSession session;
    private final BlockingQueue<String> inbound = new LinkedBlockingQueue<>();

    @BeforeEach
    void connectSimulator() throws Exception {
        when(authorizationClient.authorize(anyString(), anyString())).thenReturn(
                new AuthorizationResult(AuthorizationOutcome.ACCEPTED, AuthorizationReasonCode.ALLOWED));
        stations.save(new ChargingStationEntity(
                STATION_ID, "OCPP Observed Simulator", StationStatus.OFFLINE, null, "org_voltgrid_default", null));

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
        // A protocol response waits for the server to register the connection and finish recovery.
        String heartbeatId = UUID.randomUUID().toString();
        session.sendMessage(new TextMessage("[2,\"" + heartbeatId + "\",\"Heartbeat\",{}]"));
        awaitCallResult(heartbeatId);
    }

    @AfterEach
    void disconnectSimulator() throws Exception {
        if (session != null && session.isOpen()) {
            session.close();
        }
    }

    @Test
    void acceptedCallResultIsNotObservedUntilMatchingTransactionEvent() throws Exception {
        int remoteStartId = 61001;
        var start = commandService.requestStartTransaction(
                STATION_ID, 1, "RFID-OBSERVED-1", String.valueOf(remoteStartId),
                "obs-start-" + UUID.randomUUID());

        JsonNode startCall = awaitOutboundCall("RequestStartTransaction");
        String messageId = startCall.get(1).asString();
        assertThat(messageId).isEqualTo(start.messageId());

        // Accepted acknowledges the CALL only — no transactionId yet, so correlation is free to bind later.
        session.sendMessage(new TextMessage("""
                [3,"%s",{"status":"Accepted"}]
                """.formatted(messageId).trim()));

        awaitCommandStatus(start.id(), CommandStatus.ACCEPTED);
        var accepted = commandService.getCommand(start.id()).orElseThrow();
        assertThat(accepted.status()).isEqualTo(CommandStatus.ACCEPTED);
        assertThat(accepted.observedAt())
                .as("Accepted CALLRESULT must not establish physical charging observation")
                .isNull();
        assertThat(accepted.transactionId()).isNull();

        // OCPP transactionId is ≤36 chars; correlation rejects longer ids.
        String txId = UUID.randomUUID().toString();
        session.sendMessage(new TextMessage("""
                [2,"tx-started-obs","TransactionEvent",{
                  "eventType":"Started",
                  "timestamp":"2026-12-01T10:40:00Z",
                  "triggerReason":"Authorized",
                  "seqNo":0,
                  "transactionInfo":{"transactionId":"%s","remoteStartId":%d},
                  "evse":{"id":1,"connectorId":1}
                }]
                """.formatted(txId, remoteStartId).replace("\n", "").trim()));

        JsonNode txResult = awaitCallResult("tx-started-obs");
        assertThat(txResult.get(0).asInt()).isEqualTo(3);

        awaitCommandStatus(start.id(), CommandStatus.OBSERVED);
        var observed = commandService.getCommand(start.id()).orElseThrow();
        assertThat(observed.status()).isEqualTo(CommandStatus.OBSERVED);
        assertThat(observed.observedAt()).isNotNull();
        assertThat(observed.transactionId()).isEqualTo(txId);
        assertThat(session.isOpen()).isTrue();
    }

    @Test
    void unmatchedRemoteStartIdTransactionEventDoesNotObserve() throws Exception {
        int remoteStartId = 61002;
        var start = commandService.requestStartTransaction(
                STATION_ID, 1, "RFID-OBSERVED-2", String.valueOf(remoteStartId),
                "obs-unmatched-" + UUID.randomUUID());

        JsonNode startCall = awaitOutboundCall("RequestStartTransaction");
        session.sendMessage(new TextMessage("""
                [3,"%s",{"status":"Accepted"}]
                """.formatted(startCall.get(1).asString()).trim()));
        awaitCommandStatus(start.id(), CommandStatus.ACCEPTED);

        session.sendMessage(new TextMessage("""
                [2,"tx-unmatched-obs","TransactionEvent",{
                  "eventType":"Started",
                  "timestamp":"2026-12-01T10:41:00Z",
                  "triggerReason":"Authorized",
                  "seqNo":0,
                  "transactionInfo":{"transactionId":"sim-unmatch-tx-01","remoteStartId":99999},
                  "evse":{"id":1,"connectorId":1}
                }]
                """.replace("\n", "").trim()));
        awaitCallResult("tx-unmatched-obs");

        Thread.sleep(300);
        var stillAccepted = commandService.getCommand(start.id()).orElseThrow();
        assertThat(stillAccepted.status()).isEqualTo(CommandStatus.ACCEPTED);
        assertThat(stillAccepted.observedAt()).isNull();
        assertThat(session.isOpen()).isTrue();
    }

    @Test
    void stopAcceptedCallResultIsNotObservedUntilMatchingEndedTransactionEvent() throws Exception {
        int remoteStartId = 61003;
        String txId = UUID.randomUUID().toString();

        var start = commandService.requestStartTransaction(
                STATION_ID, 1, "RFID-OBSERVED-STOP", String.valueOf(remoteStartId),
                "obs-stop-start-" + UUID.randomUUID());
        JsonNode startCall = awaitOutboundCall("RequestStartTransaction");
        session.sendMessage(new TextMessage("""
                [3,"%s",{"status":"Accepted"}]
                """.formatted(startCall.get(1).asString()).trim()));
        awaitCommandStatus(start.id(), CommandStatus.ACCEPTED);

        session.sendMessage(new TextMessage("""
                [2,"tx-started-for-stop","TransactionEvent",{
                  "eventType":"Started",
                  "timestamp":"2026-12-02T04:50:00Z",
                  "triggerReason":"Authorized",
                  "seqNo":0,
                  "transactionInfo":{"transactionId":"%s","remoteStartId":%d},
                  "evse":{"id":1,"connectorId":1}
                }]
                """.formatted(txId, remoteStartId).replace("\n", "").trim()));
        awaitCallResult("tx-started-for-stop");
        awaitCommandStatus(start.id(), CommandStatus.OBSERVED);

        var stop = commandService.requestStopTransaction(
                STATION_ID, txId, "obs-stop-" + UUID.randomUUID());
        JsonNode stopCall = awaitOutboundCall("RequestStopTransaction");
        String stopMessageId = stopCall.get(1).asString();
        assertThat(stopMessageId).isEqualTo(stop.messageId());

        session.sendMessage(new TextMessage("""
                [3,"%s",{"status":"Accepted"}]
                """.formatted(stopMessageId).trim()));

        awaitCommandStatus(stop.id(), CommandStatus.ACCEPTED);
        var acceptedStop = commandService.getCommand(stop.id()).orElseThrow();
        assertThat(acceptedStop.status()).isEqualTo(CommandStatus.ACCEPTED);
        assertThat(acceptedStop.observedAt())
                .as("Accepted RequestStop CALLRESULT must not claim Ended observation")
                .isNull();

        session.sendMessage(new TextMessage("""
                [2,"tx-ended-obs","TransactionEvent",{
                  "eventType":"Ended",
                  "timestamp":"2026-12-02T04:55:00Z",
                  "triggerReason":"RemoteStop",
                  "seqNo":1,
                  "transactionInfo":{"transactionId":"%s"},
                  "evse":{"id":1,"connectorId":1}
                }]
                """.formatted(txId).replace("\n", "").trim()));
        awaitCallResult("tx-ended-obs");

        awaitCommandStatus(stop.id(), CommandStatus.OBSERVED);
        var observedStop = commandService.getCommand(stop.id()).orElseThrow();
        assertThat(observedStop.status()).isEqualTo(CommandStatus.OBSERVED);
        assertThat(observedStop.observedAt()).isNotNull();
        assertThat(observedStop.transactionId()).isEqualTo(txId);
        assertThat(session.isOpen()).isTrue();
    }

    @Test
    void unmatchedTransactionIdEndedEventDoesNotObserveStop() throws Exception {
        int remoteStartId = 61004;
        String ownedTx = UUID.randomUUID().toString();
        String foreignTx = UUID.randomUUID().toString();

        var start = commandService.requestStartTransaction(
                STATION_ID, 1, "RFID-OBSERVED-STOP-2", String.valueOf(remoteStartId),
                "obs-stop-unmatch-start-" + UUID.randomUUID());
        JsonNode startCall = awaitOutboundCall("RequestStartTransaction");
        session.sendMessage(new TextMessage("""
                [3,"%s",{"status":"Accepted"}]
                """.formatted(startCall.get(1).asString()).trim()));
        awaitCommandStatus(start.id(), CommandStatus.ACCEPTED);

        session.sendMessage(new TextMessage("""
                [2,"tx-started-unmatch-stop","TransactionEvent",{
                  "eventType":"Started",
                  "timestamp":"2026-12-02T04:56:00Z",
                  "triggerReason":"Authorized",
                  "seqNo":0,
                  "transactionInfo":{"transactionId":"%s","remoteStartId":%d},
                  "evse":{"id":1,"connectorId":1}
                }]
                """.formatted(ownedTx, remoteStartId).replace("\n", "").trim()));
        awaitCallResult("tx-started-unmatch-stop");
        awaitCommandStatus(start.id(), CommandStatus.OBSERVED);

        var stop = commandService.requestStopTransaction(
                STATION_ID, ownedTx, "obs-stop-unmatch-" + UUID.randomUUID());
        JsonNode stopCall = awaitOutboundCall("RequestStopTransaction");
        session.sendMessage(new TextMessage("""
                [3,"%s",{"status":"Accepted"}]
                """.formatted(stopCall.get(1).asString()).trim()));
        awaitCommandStatus(stop.id(), CommandStatus.ACCEPTED);

        // Ended for a never-started foreign txId must not correlate the stop command.
        // Processor may CALLRESULT or CALLERROR; either way the Accepted stop stays unobserved.
        session.sendMessage(new TextMessage("""
                [2,"tx-ended-foreign","TransactionEvent",{
                  "eventType":"Ended",
                  "timestamp":"2026-12-02T04:57:00Z",
                  "triggerReason":"RemoteStop",
                  "seqNo":1,
                  "transactionInfo":{"transactionId":"%s"},
                  "evse":{"id":1,"connectorId":1}
                }]
                """.formatted(foreignTx).replace("\n", "").trim()));
        drainInboundBriefly(Duration.ofSeconds(2));

        var stillAccepted = commandService.getCommand(stop.id()).orElseThrow();
        assertThat(stillAccepted.status()).isEqualTo(CommandStatus.ACCEPTED);
        assertThat(stillAccepted.observedAt()).isNull();
        assertThat(session.isOpen()).isTrue();
    }

    private JsonNode awaitOutboundCall(String action) throws Exception {
        long deadline = System.nanoTime() + Duration.ofSeconds(10).toNanos();
        while (System.nanoTime() < deadline) {
            String payload = inbound.poll(200, TimeUnit.MILLISECONDS);
            if (payload == null) {
                continue;
            }
            JsonNode frame = JSON.readTree(payload);
            if (frame.isArray() && frame.size() >= 3
                    && frame.get(0).asInt() == 2
                    && action.equals(frame.get(2).asString())) {
                return frame;
            }
        }
        throw new AssertionError("Timed out waiting for outbound CALL " + action);
    }

    private JsonNode awaitCallResult(String messageId) throws Exception {
        long deadline = System.nanoTime() + Duration.ofSeconds(10).toNanos();
        while (System.nanoTime() < deadline) {
            String payload = inbound.poll(200, TimeUnit.MILLISECONDS);
            if (payload == null) {
                continue;
            }
            JsonNode frame = JSON.readTree(payload);
            if (frame.isArray() && frame.size() >= 2
                    && frame.get(0).asInt() == 3
                    && messageId.equals(frame.get(1).asString())) {
                return frame;
            }
        }
        throw new AssertionError("Timed out waiting for CALLRESULT " + messageId);
    }

    private void awaitCommandStatus(UUID commandId, CommandStatus expected) throws Exception {
        long deadline = System.nanoTime() + Duration.ofSeconds(10).toNanos();
        while (System.nanoTime() < deadline) {
            var status = commandService.getCommand(commandId).map(c -> c.status()).orElse(null);
            if (expected.equals(status)) {
                return;
            }
            Thread.sleep(50);
        }
        throw new AssertionError("Timed out waiting for command " + commandId + " status " + expected
                + " (was " + commandService.getCommand(commandId).map(c -> c.status()).orElse(null) + ")");
    }

    private void drainInboundBriefly(Duration budget) throws Exception {
        long deadline = System.nanoTime() + budget.toNanos();
        while (System.nanoTime() < deadline) {
            inbound.poll(50, TimeUnit.MILLISECONDS);
        }
    }
}
