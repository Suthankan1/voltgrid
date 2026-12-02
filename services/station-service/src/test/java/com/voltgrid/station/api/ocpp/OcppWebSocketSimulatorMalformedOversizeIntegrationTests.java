package com.voltgrid.station.api.ocpp;

import com.voltgrid.station.application.AuthorizationClient;
import com.voltgrid.station.application.AuthorizationOutcome;
import com.voltgrid.station.application.AuthorizationReasonCode;
import com.voltgrid.station.application.AuthorizationResult;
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
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketHttpHeaders;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.client.standard.StandardWebSocketClient;
import org.springframework.web.socket.handler.TextWebSocketHandler;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.net.URI;
import java.time.Duration;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

/**
 * Live OCPP WebSocket: malformed / invalid frames close with BAD_DATA;
 * schema FormatViolation / NotImplemented return CALLERROR and keep the session;
 * oversized text is rejected without creating commands.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "voltgrid.security.require-auth=false",
        "voltgrid.ocpp.auth-required=false",
        "voltgrid.ocpp.require-secure-transport=false",
        "voltgrid.ocpp.max-text-message-bytes=2048",
        "voltgrid.station.command-dispatch.recovery-enabled=false",
        "voltgrid.station.command-timeout.enabled=false",
        "voltgrid.kafka.outbox.relay-enabled=false"
})
@Import(PostgresTestConfiguration.class)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class OcppWebSocketSimulatorMalformedOversizeIntegrationTests {

    private static final String STATION_ID = "STATION-OCPP-SIM-MALFORMED-01";
    private static final JsonMapper JSON = JsonMapper.builder().build();

    @LocalServerPort
    private int port;

    @Autowired
    private ChargingStationJpaRepository stations;

    @Autowired
    private StationCommandJpaRepository commands;

    @MockitoBean
    private AuthorizationClient authorizationClient;

    private WebSocketSession session;
    private final BlockingQueue<String> inbound = new LinkedBlockingQueue<>();
    private final AtomicReference<CloseStatus> closeStatus = new AtomicReference<>();
    private final AtomicReference<CountDownLatch> closedLatch = new AtomicReference<>();

    @BeforeEach
    void connectSimulator() throws Exception {
        when(authorizationClient.authorize(anyString(), anyString())).thenReturn(
                new AuthorizationResult(AuthorizationOutcome.ACCEPTED, AuthorizationReasonCode.ALLOWED));
        stations.save(new ChargingStationEntity(
                STATION_ID, "OCPP Malformed Simulator", StationStatus.OFFLINE, null, "org_voltgrid_default", null));

        inbound.clear();
        closeStatus.set(null);
        reconnect();
    }

    @AfterEach
    void disconnectSimulator() throws Exception {
        if (session != null && session.isOpen()) {
            session.close();
        }
    }

    @Test
    void malformedJsonClosesSessionWithoutCreatingCommands() throws Exception {
        long before = commands.count();
        session.sendMessage(new TextMessage("{not-json"));

        awaitSessionClosed(10);
        assertThat(closeStatus.get()).isNotNull();
        assertThat(closeStatus.get().getCode()).isEqualTo(CloseStatus.BAD_DATA.getCode());
        assertThat(commands.count()).isEqualTo(before);
    }

    @Test
    void invalidOcppFrameClosesSessionWithoutCreatingCommands() throws Exception {
        long before = commands.count();
        session.sendMessage(new TextMessage("[1,\"only-two-fields\"]"));

        awaitSessionClosed(10);
        assertThat(closeStatus.get().getCode()).isEqualTo(CloseStatus.BAD_DATA.getCode());
        assertThat(commands.count()).isEqualTo(before);
    }

    @Test
    void formatViolationCallErrorKeepsSessionOpen() throws Exception {
        session.sendMessage(new TextMessage("""
                [2,"boot-malformed","BootNotification",{"reason":"PowerUp","chargingStation":{"model":"Sim"}}]
                """.trim()));

        JsonNode error = awaitCallError("boot-malformed");
        assertThat(error.get(2).asString()).isEqualTo("FormatViolation");
        assertThat(session.isOpen()).isTrue();

        session.sendMessage(new TextMessage("""
                [2,"hb-after-format","Heartbeat",{}]
                """.trim()));
        JsonNode heartbeat = awaitCallResult("hb-after-format");
        assertThat(heartbeat.get(0).asInt()).isEqualTo(3);
        assertThat(session.isOpen()).isTrue();
        assertThat(closedLatch.get().getCount()).isEqualTo(1);
    }

    @Test
    void oversizeTextMessageClosesSessionWithoutCreatingCommands() throws Exception {
        long before = commands.count();
        String padding = "x".repeat(2500);
        String oversize = """
                [2,"oversize-1","Heartbeat",{"pad":"%s"}]
                """.formatted(padding).replace("\n", "").trim();
        assertThat(oversize.length()).isGreaterThan(2048);

        // Under CI load the container may close during send; treat that as the rejection path.
        try {
            session.sendMessage(new TextMessage(oversize));
        } catch (Exception sendFailure) {
            assertThat(sendFailure).isInstanceOfAny(
                    java.io.IOException.class,
                    IllegalStateException.class);
        }

        awaitSessionClosed(10);
        assertThat(closeStatus.get()).isNotNull();
        // Handler uses TOO_BIG_TO_PROCESS; container may surface alternate close codes depending on path.
        assertThat(closeStatus.get().getCode()).isIn(
                CloseStatus.TOO_BIG_TO_PROCESS.getCode(),
                CloseStatus.BAD_DATA.getCode(),
                CloseStatus.PROTOCOL_ERROR.getCode(),
                CloseStatus.NO_CLOSE_FRAME.getCode());
        assertThat(commands.count()).isEqualTo(before);
    }

    @Test
    void emptyTextMessageClosesSessionWithoutCreatingCommands() throws Exception {
        long before = commands.count();
        try {
            session.sendMessage(new TextMessage(""));
        } catch (Exception sendFailure) {
            assertThat(sendFailure).isInstanceOfAny(
                    java.io.IOException.class,
                    IllegalStateException.class,
                    IllegalArgumentException.class);
        }

        awaitSessionClosed(10);
        assertThat(closeStatus.get()).isNotNull();
        assertThat(closeStatus.get().getCode()).isIn(
                CloseStatus.BAD_DATA.getCode(),
                CloseStatus.PROTOCOL_ERROR.getCode(),
                CloseStatus.NO_CLOSE_FRAME.getCode());
        assertThat(commands.count()).isEqualTo(before);
    }

    @Test
    void invalidMessageTypeIdClosesSessionWithoutCreatingCommands() throws Exception {
        long before = commands.count();
        // MessageTypeId 99 is not CALL/CALLRESULT/CALLERROR — IllegalArgumentException → BAD_DATA.
        session.sendMessage(new TextMessage("[99,\"bad-type\",\"Heartbeat\",{}]"));

        awaitSessionClosed(10);
        assertThat(closeStatus.get().getCode()).isEqualTo(CloseStatus.BAD_DATA.getCode());
        assertThat(commands.count()).isEqualTo(before);
    }

    @Test
    void nonStringMessageIdClosesSessionWithoutCreatingCommands() throws Exception {
        long before = commands.count();
        session.sendMessage(new TextMessage("[2,42,\"Heartbeat\",{}]"));

        awaitSessionClosed(10);
        assertThat(closeStatus.get().getCode()).isEqualTo(CloseStatus.BAD_DATA.getCode());
        assertThat(commands.count()).isEqualTo(before);
    }

    @Test
    void callMissingPayloadClosesSessionWithoutCreatingCommands() throws Exception {
        long before = commands.count();
        // CALL must be length 4 with object payload (validateCall).
        session.sendMessage(new TextMessage("[2,\"missing-payload\",\"Heartbeat\"]"));

        awaitSessionClosed(10);
        assertThat(closeStatus.get().getCode()).isEqualTo(CloseStatus.BAD_DATA.getCode());
        assertThat(commands.count()).isEqualTo(before);
    }

    @Test
    void unknownActionCallErrorKeepsSessionOpen() throws Exception {
        session.sendMessage(new TextMessage("""
                [2,"unknown-action-1","TotallyFakeAction",{}]
                """.trim()));

        JsonNode error = awaitCallError("unknown-action-1");
        assertThat(error.get(2).asString()).isEqualTo("NotImplemented");
        assertThat(session.isOpen()).isTrue();

        session.sendMessage(new TextMessage("""
                [2,"hb-after-unknown","Heartbeat",{}]
                """.trim()));
        JsonNode heartbeat = awaitCallResult("hb-after-unknown");
        assertThat(heartbeat.get(0).asInt()).isEqualTo(3);
        assertThat(session.isOpen()).isTrue();
        assertThat(closedLatch.get().getCount()).isEqualTo(1);
        assertThat(commands.count()).isZero();
    }

    private void reconnect() throws Exception {
        if (session != null && session.isOpen()) {
            session.close();
        }
        CountDownLatch latch = new CountDownLatch(1);
        closedLatch.set(latch);
        var headers = new WebSocketHttpHeaders();
        headers.setSecWebSocketProtocol(OcppWebSocketHandler.SUBPROTOCOL);
        session = new StandardWebSocketClient().execute(new TextWebSocketHandler() {
            @Override
            protected void handleTextMessage(WebSocketSession session, TextMessage message) {
                inbound.offer(message.getPayload());
            }

            @Override
            public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
                closeStatus.set(status);
                latch.countDown();
            }
        }, headers, URI.create("ws://127.0.0.1:" + port + "/ocpp/" + STATION_ID)).get(10, TimeUnit.SECONDS);
        assertThat(session.isOpen()).isTrue();
    }

    /**
     * Wait for the close callback, then poll until the client session reports closed.
     * CI under shard load can surface afterConnectionClosed slightly before isOpen flips.
     */
    private void awaitSessionClosed(long seconds) throws InterruptedException {
        CountDownLatch latch = closedLatch.get();
        assertThat(latch).isNotNull();
        assertThat(latch.await(seconds, TimeUnit.SECONDS))
                .as("expected WebSocket close within %ss", seconds)
                .isTrue();

        long deadline = System.nanoTime() + Duration.ofSeconds(2).toNanos();
        while (session != null && session.isOpen() && System.nanoTime() < deadline) {
            Thread.sleep(25);
        }
        assertThat(session.isOpen())
                .as("client session should report closed after close callback")
                .isFalse();
    }

    private JsonNode awaitCallError(String messageId) throws Exception {
        long deadline = System.nanoTime() + Duration.ofSeconds(10).toNanos();
        while (System.nanoTime() < deadline) {
            String payload = inbound.poll(200, TimeUnit.MILLISECONDS);
            if (payload == null) {
                continue;
            }
            JsonNode frame = JSON.readTree(payload);
            if (frame.isArray() && frame.size() >= 3
                    && frame.get(0).asInt() == 4
                    && messageId.equals(frame.get(1).asString())) {
                return frame;
            }
        }
        throw new AssertionError("Timed out waiting for CALLERROR " + messageId);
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
}
