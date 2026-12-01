package com.voltgrid.station.api.ocpp;

import com.voltgrid.station.application.AuthorizationClient;
import com.voltgrid.station.application.AuthorizationOutcome;
import com.voltgrid.station.application.AuthorizationReasonCode;
import com.voltgrid.station.application.AuthorizationResult;
import com.voltgrid.station.application.StationMeterValueService;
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

import java.math.BigDecimal;
import java.net.URI;
import java.time.Instant;
import java.util.UUID;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

/**
 * Live OCPP WebSocket MeterValues cells excluded from dossier 08:
 * RFC3339 offset timestamps and unit normalization over real transport.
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
class OcppWebSocketSimulatorMeterValuesIntegrationTests {

    private static final String STATION_ID = "STATION-OCPP-SIM-METER-01";
    private static final JsonMapper JSON = JsonMapper.builder().build();

    @LocalServerPort
    private int port;

    @Autowired
    private ChargingStationJpaRepository stations;

    @Autowired
    private StationMeterValueService meterValueService;

    @MockitoBean
    private AuthorizationClient authorizationClient;

    private WebSocketSession session;
    private final BlockingQueue<String> inbound = new LinkedBlockingQueue<>();

    @BeforeEach
    void connectSimulator() throws Exception {
        when(authorizationClient.authorize(anyString(), anyString())).thenReturn(
                new AuthorizationResult(AuthorizationOutcome.ACCEPTED, AuthorizationReasonCode.ALLOWED));
        stations.save(new ChargingStationEntity(
                STATION_ID, "OCPP Meter Simulator", StationStatus.OFFLINE, null, "org_voltgrid_default", null));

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
    void meterValuesWithRfc3339OffsetNormalizeOverLiveWebSocket() throws Exception {
        String messageId = "sim-meter-" + UUID.randomUUID();
        session.sendMessage(new TextMessage("""
                [2,"%s","MeterValues",{
                  "evseId":1,
                  "meterValue":[{
                    "timestamp":"2026-12-01T17:30:00+05:30",
                    "sampledValue":[{
                      "value":12.5,
                      "context":"Sample.Periodic",
                      "measurand":"Energy.Active.Import.Register",
                      "phase":"L1",
                      "location":"Outlet",
                      "unitOfMeasure":{"unit":"kWh","multiplier":0}
                    }]
                  }]
                }]
                """.formatted(messageId).replace("\n", "").trim()));

        JsonNode result = awaitCallResult(messageId);
        assertThat(result.get(0).asInt()).isEqualTo(3);
        assertThat(session.isOpen()).isTrue();

        var samples = meterValueService.getMeterValues(STATION_ID, 1);
        assertThat(samples).isNotEmpty();
        var sample = samples.stream()
                .filter(s -> s.rawValue().compareTo(new BigDecimal("12.5")) == 0)
                .findFirst()
                .orElseThrow();
        assertThat(sample.normalizedValue()).isEqualByComparingTo(new BigDecimal("12500"));
        assertThat(sample.unit()).isEqualTo("kWh");
        assertThat(sample.sampledAt()).isEqualTo(Instant.parse("2026-12-01T12:00:00Z"));
    }

    @Test
    void duplicateMeterValuesOverLiveWebSocketRemainIdempotent() throws Exception {
        String messageId1 = "sim-meter-dup-a-" + UUID.randomUUID();
        String messageId2 = "sim-meter-dup-b-" + UUID.randomUUID();
        String frameBody = """
                {
                  "evseId":2,
                  "meterValue":[{
                    "timestamp":"2026-12-01T12:00:00Z",
                    "sampledValue":[{
                      "value":500.0,
                      "context":"Sample.Periodic",
                      "measurand":"Energy.Active.Import.Register",
                      "location":"Outlet",
                      "unitOfMeasure":{"unit":"Wh","multiplier":0}
                    }]
                  }]
                }
                """.replace("\n", "").trim();

        session.sendMessage(new TextMessage("[2,\"%s\",\"MeterValues\",%s]".formatted(messageId1, frameBody)));
        awaitCallResult(messageId1);

        session.sendMessage(new TextMessage("[2,\"%s\",\"MeterValues\",%s]".formatted(messageId2, frameBody)));
        awaitCallResult(messageId2);

        var samples = meterValueService.getMeterValues(STATION_ID, 2).stream()
                .filter(s -> s.rawValue().compareTo(new BigDecimal("500.0")) == 0
                        || s.rawValue().compareTo(new BigDecimal("500")) == 0)
                .toList();
        assertThat(samples).hasSize(1);
        assertThat(session.isOpen()).isTrue();
    }

    private JsonNode awaitCallResult(String messageId) throws Exception {
        long deadline = System.nanoTime() + java.time.Duration.ofSeconds(10).toNanos();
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
