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
import tools.jackson.databind.json.JsonMapper;

import java.net.URI;
import java.util.UUID;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

/**
 * Live WS AUTH-01 revocation cell: INACTIVE_TOKEN rejects before RequestStart CALL.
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
                STATION_ID, "AUTH-01 Revocation Simulator", StationStatus.OFFLINE, null, "org_voltgrid_default", null));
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
}
