package com.voltgrid.station.application;

import com.voltgrid.station.api.ocpp.OcppMessageProcessor;
import com.voltgrid.station.domain.CommandStatus;
import com.voltgrid.station.domain.StationStatus;
import com.voltgrid.station.infrastructure.persistence.jpa.ChargingStationEntity;
import com.voltgrid.station.infrastructure.persistence.jpa.ChargingStationJpaRepository;
import com.voltgrid.station.infrastructure.persistence.jpa.StationCommandDispatchRepository;
import com.voltgrid.station.support.PostgresTestConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

@SpringBootTest(properties = {
        "voltgrid.security.require-auth=false",
        "voltgrid.station.command-dispatch.recovery-enabled=false"
})
@Import(PostgresTestConfiguration.class)
class StationCommandStopOwnershipIntegrationTests {

    private static final String STATION_ID = "STATION-STOP-OWN-01";

    @Autowired
    private StationCommandService commandService;

    @Autowired
    private OcppMessageProcessor messageProcessor;

    @Autowired
    private ChargingStationJpaRepository stationRepository;

    @Autowired
    private StationCommandDispatchRepository dispatchRepository;

    @MockitoBean
    private AuthorizationClient authorizationClient;

    private final AtomicInteger sendAttempts = new AtomicInteger();

    @BeforeEach
    void setup() {
        sendAttempts.set(0);
        when(authorizationClient.authorize(anyString(), anyString())).thenReturn(
                new AuthorizationResult(AuthorizationOutcome.ACCEPTED, AuthorizationReasonCode.ALLOWED));
        stationRepository.save(new ChargingStationEntity(
                STATION_ID, "Stop Ownership", StationStatus.ONLINE, null, "org_voltgrid_default", null));
        commandService.setCommandSender(new OcppCommandSender() {
            @Override
            public boolean sendCall(String stationId, String messageId, String action, String payloadJson) {
                sendAttempts.incrementAndGet();
                return true;
            }

            @Override
            public boolean isStationConnected(String stationId) {
                return true;
            }
        });
    }

    @Test
    void rejectsUnknownTransactionBeforeWireDispatch() {
        long dispatchesBefore = dispatchRepository.count();
        assertThatThrownBy(() -> commandService.requestStopTransaction(
                STATION_ID, "tx-missing-" + UUID.randomUUID(), "stop-missing-" + UUID.randomUUID()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Unknown or unowned transaction");
        assertThat(sendAttempts.get()).isZero();
        assertThat(dispatchRepository.count()).isEqualTo(dispatchesBefore);
    }

    @Test
    void rejectsEndedTransactionBeforeWireDispatch() {
        String txId = "tx-ended-" + UUID.randomUUID();
        messageProcessor.process(STATION_ID, """
                [2, "start-%s", "TransactionEvent", {
                  "eventType":"Started","timestamp":"2026-12-01T10:00:00Z",
                  "triggerReason":"Authorized","seqNo":0,
                  "transactionInfo":{"transactionId":"%s"},
                  "evse":{"id":1,"connectorId":1}
                }]
                """.formatted(txId, txId));
        messageProcessor.process(STATION_ID, """
                [2, "end-%s", "TransactionEvent", {
                  "eventType":"Ended","timestamp":"2026-12-01T10:05:00Z",
                  "triggerReason":"EVDeparted","seqNo":1,
                  "transactionInfo":{"transactionId":"%s"}
                }]
                """.formatted(txId, txId));

        long dispatchesBefore = dispatchRepository.count();
        assertThatThrownBy(() -> commandService.requestStopTransaction(
                STATION_ID, txId, "stop-ended-" + UUID.randomUUID()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("not active");
        assertThat(sendAttempts.get()).isZero();
        assertThat(dispatchRepository.count()).isEqualTo(dispatchesBefore);
    }

    @Test
    void allowsStopForActiveTransactionAndCopiesEvse() {
        String txId = "tx-active-" + UUID.randomUUID();
        messageProcessor.process(STATION_ID, """
                [2, "start-%s", "TransactionEvent", {
                  "eventType":"Started","timestamp":"2026-12-01T10:00:00Z",
                  "triggerReason":"Authorized","seqNo":0,
                  "transactionInfo":{"transactionId":"%s"},
                  "evse":{"id":7,"connectorId":2}
                }]
                """.formatted(txId, txId));

        var stop = commandService.requestStopTransaction(STATION_ID, txId, "stop-active-" + UUID.randomUUID());
        assertThat(stop.status()).isEqualTo(CommandStatus.PENDING);
        assertThat(stop.evseId()).isEqualTo(7);
        assertThat(sendAttempts.get()).isEqualTo(1);
    }

    @Test
    void allowsStopWhenAcceptedRemoteStartOwnsTransactionId() {
        var start = commandService.requestStartTransaction(
                STATION_ID, 3, "RFID-STOP-OWN", "44001", "start-own-" + UUID.randomUUID());
        commandService.handleCommandResponse(STATION_ID, start.messageId(), """
                {"status":"Accepted","transactionId":"tx-from-accepted"}
                """);
        assertThat(commandService.getCommand(start.id()).orElseThrow().status())
                .isEqualTo(CommandStatus.ACCEPTED);

        var stop = commandService.requestStopTransaction(
                STATION_ID, "tx-from-accepted", "stop-accepted-" + UUID.randomUUID());
        assertThat(stop.status()).isEqualTo(CommandStatus.PENDING);
        assertThat(stop.evseId()).isEqualTo(3);
        assertThat(sendAttempts.get()).isGreaterThanOrEqualTo(1);
    }
}
