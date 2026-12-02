package com.voltgrid.station.api.ocpp;

import com.voltgrid.station.application.AuthorizationClient;
import com.voltgrid.station.application.AuthorizationOutcome;
import com.voltgrid.station.application.AuthorizationReasonCode;
import com.voltgrid.station.application.AuthorizationResult;
import com.voltgrid.station.application.StationCommandService;
import com.voltgrid.station.application.security.AdministrativeAuditService;
import com.voltgrid.station.application.security.StationCredentialService;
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
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketHttpHeaders;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.client.standard.StandardWebSocketClient;
import org.springframework.web.socket.handler.TextWebSocketHandler;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Base64;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

/**
 * Live OCPP WebSocket mid-session station credential revoke fail-closed
 * (VG-202 R.5 / VG-208 simulator residual): revoke while connected → session
 * POLICY_VIOLATION, no further dispatch, CREDENTIAL_REVOKED audit retained.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "voltgrid.security.require-auth=false",
        "voltgrid.ocpp.auth-required=true",
        "voltgrid.ocpp.require-secure-transport=false",
        "voltgrid.station.command-dispatch.recovery-enabled=false",
        "voltgrid.station.command-timeout.enabled=false",
        "voltgrid.kafka.outbox.relay-enabled=false"
})
@Import(PostgresTestConfiguration.class)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class OcppWebSocketSimulatorCredentialRevokeIntegrationTests {

    private static final String STATION_ID = "STATION-OCPP-SIM-CRED-REVOKE-01";
    private static final String ORG_ID = "org_voltgrid_default";
    private static final String PASSWORD = "RevokeLiveWsPass123!";
    private static final JsonMapper JSON = JsonMapper.builder().build();

    @LocalServerPort
    private int port;

    @Autowired
    private StationCredentialService credentialService;

    @Autowired
    private AdministrativeAuditService auditService;

    @Autowired
    private StationCommandService commandService;

    @Autowired
    private OcppWebSocketHandler webSocketHandler;

    @Autowired
    private ChargingStationJpaRepository stations;

    @MockitoBean
    private AuthorizationClient authorizationClient;

    private WebSocketSession session;
    private final BlockingQueue<String> inbound = new LinkedBlockingQueue<>();
    private final AtomicReference<CloseStatus> closeStatus = new AtomicReference<>();
    private final AtomicReference<CountDownLatch> closedLatch = new AtomicReference<>();

    @BeforeEach
    void connectAuthenticatedSimulator() throws Exception {
        when(authorizationClient.authorize(anyString(), anyString())).thenReturn(
                new AuthorizationResult(AuthorizationOutcome.ACCEPTED, AuthorizationReasonCode.ALLOWED));

        stations.save(new ChargingStationEntity(
                STATION_ID, "Credential Revoke Simulator", StationStatus.OFFLINE, null, ORG_ID, null));
        credentialService.provisionCredential(STATION_ID, PASSWORD, "test-admin", ORG_ID);

        inbound.clear();
        closeStatus.set(null);
        closedLatch.set(new CountDownLatch(1));

        var headers = new WebSocketHttpHeaders();
        headers.setSecWebSocketProtocol(OcppWebSocketHandler.SUBPROTOCOL);
        String basic = Base64.getEncoder().encodeToString(
                (STATION_ID + ":" + PASSWORD).getBytes(StandardCharsets.UTF_8));
        headers.set("Authorization", "Basic " + basic);

        session = new StandardWebSocketClient().execute(new TextWebSocketHandler() {
            @Override
            protected void handleTextMessage(WebSocketSession session, TextMessage message) {
                inbound.offer(message.getPayload());
            }

            @Override
            public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
                closeStatus.set(status);
                CountDownLatch latch = closedLatch.get();
                if (latch != null) {
                    latch.countDown();
                }
            }
        }, headers, URI.create("ws://127.0.0.1:" + port + "/ocpp/" + STATION_ID)).get(10, TimeUnit.SECONDS);

        assertThat(session.isOpen()).isTrue();
        commandService.setCommandSender(webSocketHandler);
        awaitCondition(() -> webSocketHandler.isStationConnected(STATION_ID), Duration.ofSeconds(5));
    }

    @AfterEach
    void disconnectSimulator() throws Exception {
        if (session != null && session.isOpen()) {
            session.close();
        }
    }

    @Test
    void midSessionCredentialRevokeClosesLiveSocketAndBlocksDispatch() throws Exception {
        session.sendMessage(new TextMessage("[2,\"hb-before-revoke\",\"Heartbeat\",{}]"));
        JsonNode heartbeat = awaitCallResult("hb-before-revoke");
        assertThat(heartbeat.get(0).asInt()).isEqualTo(3);
        assertThat(session.isOpen()).isTrue();

        boolean revoked = credentialService.revokeCredential(STATION_ID, "test-admin", ORG_ID);
        assertThat(revoked).isTrue();

        assertThat(closedLatch.get().await(10, TimeUnit.SECONDS))
                .as("revoke afterCommit must terminate the live OCPP session")
                .isTrue();
        assertThat(closeStatus.get()).isNotNull();
        assertThat(closeStatus.get().getCode()).isEqualTo(CloseStatus.POLICY_VIOLATION.getCode());
        assertThat(closeStatus.get().getReason()).containsIgnoringCase("Credential revoked");

        assertThat(webSocketHandler.isStationConnected(STATION_ID)).isFalse();
        assertThat(webSocketHandler.sendCall(STATION_ID, "m-after-revoke", "RequestStartTransaction", "{}"))
                .isFalse();

        var audit = auditService.findEvents(ORG_ID, 0, 50).getContent();
        assertThat(audit)
                .anyMatch(e -> "CREDENTIAL_REVOKED".equals(e.getEventType())
                        && STATION_ID.equals(e.getResourceId()));
    }

    private JsonNode awaitCallResult(String messageId) throws Exception {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(10);
        while (System.nanoTime() < deadline) {
            String payload = inbound.poll(200, TimeUnit.MILLISECONDS);
            if (payload == null) {
                continue;
            }
            JsonNode node = JSON.readTree(payload);
            if (node.isArray() && node.size() >= 2 && messageId.equals(node.get(1).asString())) {
                return node;
            }
        }
        throw new AssertionError("Timed out waiting for CALLRESULT " + messageId);
    }

    private static void awaitCondition(java.util.concurrent.Callable<Boolean> condition, Duration timeout)
            throws Exception {
        long deadline = System.nanoTime() + timeout.toNanos();
        while (System.nanoTime() < deadline) {
            if (Boolean.TRUE.equals(condition.call())) {
                return;
            }
            Thread.sleep(50);
        }
        throw new AssertionError("Condition not met within " + timeout);
    }
}
