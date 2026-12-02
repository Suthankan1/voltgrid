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
import tools.jackson.databind.json.JsonMapper;

import java.net.URI;
import java.time.Duration;
import java.util.UUID;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

/**
 * Live WS AUTH-01 revocation matrix (dossier 08 companion after #192 / dossier 10):
 * first-shot INACTIVE_TOKEN, revoke-on-retry after recoverable failed send, and
 * late Accepted CALLRESULT ignored after auth-revoke REJECTED.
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
class OcppWebSocketSimulatorAuth01RevocationIntegrationTests {

    private static final String STATION_ID = "STATION-OCPP-SIM-AUTH01-01";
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
                STATION_ID, "AUTH-01 Revocation Simulator", StationStatus.OFFLINE, null, "org_voltgrid_default", null));
        inbound.clear();
        commandService.setCommandSender(webSocketHandler);
        dispatchRelay.setCommandSender(webSocketHandler);
        var headers = new WebSocketHttpHeaders();
        headers.setSecWebSocketProtocol(OcppWebSocketHandler.SUBPROTOCOL);
        session = new StandardWebSocketClient().execute(new TextWebSocketHandler() {
            @Override
            protected void handleTextMessage(WebSocketSession session, TextMessage message) {
                inbound.offer(message.getPayload());
            }
        }, headers, URI.create("ws://127.0.0.1:" + port + "/ocpp/" + STATION_ID)).get(10, TimeUnit.SECONDS);
        assertThat(session.isOpen()).isTrue();
        // Barrier: a Heartbeat CALLRESULT proves afterConnectionEstablished (including recoverOutstandingDispatches) finished.
        String hbId = "hb-ready-" + UUID.randomUUID();
        session.sendMessage(new TextMessage("[2,\"" + hbId + "\",\"Heartbeat\",{}]"));
        String hbAck = inbound.poll(5, TimeUnit.SECONDS);
        assertThat(hbAck).isNotNull().contains(hbId);
        inbound.clear();
    }

    @AfterEach
    void disconnectSimulator() throws Exception {
        if (session != null && session.isOpen()) {
            session.close();
        }
    }

    @Test
    void inactiveTokenRejectsBeforeLiveWebSocketCall() throws Exception {
        when(authorizationClient.authorize(anyString(), anyString())).thenReturn(
                new AuthorizationResult(AuthorizationOutcome.REJECTED, AuthorizationReasonCode.INACTIVE_TOKEN));

        var command = commandService.requestStartTransaction(
                STATION_ID, 1, "RFID-REVOKED-LIVE", "52001", "auth01-rev-" + UUID.randomUUID());

        assertThat(command.status()).isEqualTo(CommandStatus.REJECTED);
        assertThat(command.responsePayload()).contains("INACTIVE_TOKEN");
        assertThat(command.payload()).doesNotContain("RFID-REVOKED-LIVE");

        String stray = inbound.poll(500, TimeUnit.MILLISECONDS);
        if (stray != null) {
            assertThat(JSON.readTree(stray).get(2).asString()).isNotEqualTo("RequestStartTransaction");
        }
        assertThat(session.isOpen()).isTrue();
    }

    @Test
    void revokedTokenOnRetryDoesNotSendLiveWebSocketCall() throws Exception {
        AtomicInteger decisions = new AtomicInteger();
        when(authorizationClient.authorize(anyString(), anyString())).thenAnswer(invocation -> {
            if (decisions.incrementAndGet() == 1) {
                return new AuthorizationResult(AuthorizationOutcome.ACCEPTED, AuthorizationReasonCode.ALLOWED);
            }
            return new AuthorizationResult(AuthorizationOutcome.REJECTED, AuthorizationReasonCode.INACTIVE_TOKEN);
        });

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

        var command = commandService.requestStartTransaction(
                STATION_ID, 1, "RFID-REVOKE-RETRY", "52002", "auth01-retry-" + UUID.randomUUID());
        assertThat(command.status()).isEqualTo(CommandStatus.REQUESTED);
        assertThat(dispatchRepository.findById(command.id()).orElseThrow().getPublishedAt()).isNull();

        inbound.clear();
        commandService.setCommandSender(webSocketHandler);
        dispatchRelay.setCommandSender(webSocketHandler);

        assertThat(dispatchRelay.recoverNext()).isTrue();

        var rejected = commandService.getCommand(command.id()).orElseThrow();
        assertThat(rejected.status()).isEqualTo(CommandStatus.REJECTED);
        assertThat(rejected.responsePayload()).contains("INACTIVE_TOKEN");
        assertThat(rejected.responsePayload()).doesNotContain("RFID-REVOKE-RETRY");
        assertThat(dispatchRepository.findById(command.id()).orElseThrow().getSealedPayload()).isEmpty();

        String stray = inbound.poll(500, TimeUnit.MILLISECONDS);
        if (stray != null) {
            assertThat(JSON.readTree(stray).get(2).asString()).isNotEqualTo("RequestStartTransaction");
        }
        assertThat(session.isOpen()).isTrue();
    }

    @Test
    void lateAcceptedAfterAuthRevokeRejectIsIgnoredOverLiveWebSocket() throws Exception {
        AtomicInteger decisions = new AtomicInteger();
        when(authorizationClient.authorize(anyString(), anyString())).thenAnswer(invocation -> {
            if (decisions.incrementAndGet() == 1) {
                return new AuthorizationResult(AuthorizationOutcome.ACCEPTED, AuthorizationReasonCode.ALLOWED);
            }
            return new AuthorizationResult(AuthorizationOutcome.REJECTED, AuthorizationReasonCode.INACTIVE_TOKEN);
        });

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

        var command = commandService.requestStartTransaction(
                STATION_ID, 1, "RFID-REVOKE-LATE", "52003", "auth01-late-" + UUID.randomUUID());
        assertThat(command.status()).isEqualTo(CommandStatus.REQUESTED);

        commandService.setCommandSender(webSocketHandler);
        dispatchRelay.setCommandSender(webSocketHandler);
        assertThat(dispatchRelay.recoverNext()).isTrue();
        awaitCommandStatus(command.id(), CommandStatus.REJECTED);

        // No RequestStartTransaction CALL was written; a spurious CALLRESULT must not resurrect it.
        String fabricatedMessageId = "auth-revoke-late-" + UUID.randomUUID();
        session.sendMessage(new TextMessage("""
                [3,"%s",{"status":"Accepted","transactionId":"sim-tx-auth-revoke-late"}]
                """.formatted(fabricatedMessageId).trim()));

        awaitCommandStatus(command.id(), CommandStatus.REJECTED);
        var rejected = commands.findById(command.id()).orElseThrow();
        assertThat(rejected.getStatus()).isEqualTo(CommandStatus.REJECTED);
        assertThat(rejected.getResponsePayload()).contains("INACTIVE_TOKEN");
        assertThat(rejected.getResponsePayload()).doesNotContain("RFID-REVOKE-LATE");
        assertThat(session.isOpen()).isTrue();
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
