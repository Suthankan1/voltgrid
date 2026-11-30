package com.voltgrid.station.application;

import com.voltgrid.station.api.ocpp.OcppMessageProcessor;
import com.voltgrid.station.domain.CommandStatus;
import com.voltgrid.station.domain.StationStatus;
import com.voltgrid.station.infrastructure.persistence.jpa.ChargingStationEntity;
import com.voltgrid.station.infrastructure.persistence.jpa.ChargingStationJpaRepository;
import com.voltgrid.station.infrastructure.persistence.jpa.StationCommandDispatchRepository;
import com.voltgrid.station.infrastructure.persistence.jpa.StationCommandEntity;
import com.voltgrid.station.infrastructure.persistence.jpa.StationCommandJpaRepository;
import com.voltgrid.station.support.PostgresTestConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.lang.reflect.Field;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

@SpringBootTest(properties = {
        "voltgrid.security.require-auth=false",
        "voltgrid.station.command-dispatch.recovery-enabled=false",
        "voltgrid.station.command-timeout.enabled=false"
})
@Import(PostgresTestConfiguration.class)
class StationCommandTimeoutReconnectIntegrationTests {

    @Autowired
    private StationCommandService commandService;

    @Autowired
    private StationCommandDispatchRelay dispatchRelay;

    @Autowired
    private StationCommandJpaRepository commandRepository;

    @Autowired
    private StationCommandDispatchRepository dispatchRepository;

    @Autowired
    private ChargingStationJpaRepository stationRepository;

    @Autowired
    private OcppMessageProcessor messageProcessor;

    @MockitoBean
    private AuthorizationClient authorizationClient;

    private final List<String> outbound = new ArrayList<>();
    private final AtomicInteger sendAttempts = new AtomicInteger();

    @BeforeEach
    void setup() {
        stationRepository.save(new ChargingStationEntity(
                "STATION-TIMEOUT-01", "Timeout station", StationStatus.ONLINE, null, "org_voltgrid_default", null));
        when(authorizationClient.authorize(anyString(), anyString())).thenReturn(
                new AuthorizationResult(AuthorizationOutcome.ACCEPTED, AuthorizationReasonCode.ALLOWED));
        outbound.clear();
        sendAttempts.set(0);
        commandService.setCommandSender(successfulSender());
    }

    @Test
    void timesOutPendingCommandsWithoutRecordingAChargerRejection() {
        var command = commandService.requestStartTransaction(
                "STATION-TIMEOUT-01", 1, "RFID-PENDING", "51001", "timeout-pending-" + UUID.randomUUID());
        assertThat(command.status()).isEqualTo(CommandStatus.PENDING);
        expire(command.id());

        assertThat(commandService.checkTimeouts()).isEqualTo(1);

        var timedOut = commandService.getCommand(command.id()).orElseThrow();
        assertThat(timedOut.status()).isEqualTo(CommandStatus.TIMED_OUT);
        assertThat(timedOut.responsePayload()).satisfiesAnyOf(
                payload -> assertThat(payload).isNull(),
                payload -> assertThat(payload).doesNotContain("Rejected"));

        messageProcessor.process("STATION-TIMEOUT-01", """
                [3, "%s", {"status":"Accepted"}]
                """.formatted(command.messageId()));
        assertThat(commandService.getCommand(command.id()).orElseThrow().status()).isEqualTo(CommandStatus.TIMED_OUT);
    }

    @Test
    void abandonsExpiredRequestedDispatchSoReconnectDoesNotSend() {
        commandService.setCommandSender(failingSender());
        var command = commandService.requestStartTransaction(
                "STATION-TIMEOUT-01", 1, "RFID-REQUESTED", "51002", "timeout-requested-" + UUID.randomUUID());
        assertThat(command.status()).isEqualTo(CommandStatus.REQUESTED);
        assertThat(dispatchRepository.findById(command.id()).orElseThrow().getPublishedAt()).isNull();
        expire(command.id());

        assertThat(commandService.checkTimeouts()).isEqualTo(1);
        assertThat(commandService.getCommand(command.id()).orElseThrow().status()).isEqualTo(CommandStatus.TIMED_OUT);
        assertThat(dispatchRepository.findById(command.id()).orElseThrow().getPublishedAt()).isNotNull();
        assertThat(dispatchRepository.findById(command.id()).orElseThrow().getSealedPayload()).isEmpty();

        commandService.setCommandSender(successfulSender());
        assertThat(commandService.recoverOutstandingDispatches("STATION-TIMEOUT-01")).isZero();
        assertThat(outbound).isEmpty();
        assertThat(commandService.getCommand(command.id()).orElseThrow().status()).isEqualTo(CommandStatus.TIMED_OUT);
    }

    @Test
    void recoversRequestedCommandWhenStationReconnectsBeforeTimeout() {
        commandService.setCommandSender(failingSender());
        var command = commandService.requestStartTransaction(
                "STATION-TIMEOUT-01", 1, "RFID-RECONNECT", "51003", "timeout-reconnect-" + UUID.randomUUID());
        assertThat(command.status()).isEqualTo(CommandStatus.REQUESTED);

        commandService.handleStationDisconnect("STATION-TIMEOUT-01");
        assertThat(commandService.getCommand(command.id()).orElseThrow().status()).isEqualTo(CommandStatus.REQUESTED);

        commandService.setCommandSender(successfulSender());
        assertThat(commandService.recoverOutstandingDispatches("STATION-TIMEOUT-01")).isEqualTo(1);
        assertThat(commandService.getCommand(command.id()).orElseThrow().status()).isEqualTo(CommandStatus.PENDING);
        assertThat(outbound).anyMatch(call -> call.contains(command.messageId()));
    }

    @Test
    void doesNotTransmitAfterExpiryDuringAuthorization() {
        commandService.setCommandSender(failingSender());
        var command = commandService.requestStartTransaction(
                "STATION-TIMEOUT-01", 1, "RFID-EXPIRE-AUTH", "51005", "timeout-auth-" + UUID.randomUUID());
        assertThat(command.status()).isEqualTo(CommandStatus.REQUESTED);

        when(authorizationClient.authorize(anyString(), anyString())).thenAnswer(invocation -> {
            expire(command.id());
            return new AuthorizationResult(AuthorizationOutcome.ACCEPTED, AuthorizationReasonCode.ALLOWED);
        });
        commandService.setCommandSender(successfulSender());
        sendAttempts.set(0);
        outbound.clear();

        assertThat(dispatchRelay.recoverNext()).isTrue();
        assertThat(sendAttempts.get()).isZero();
        assertThat(outbound).isEmpty();

        var updated = commandService.getCommand(command.id()).orElseThrow();
        assertThat(updated.status()).isEqualTo(CommandStatus.UNCERTAIN);
        assertThat(updated.responsePayload()).contains("expired before transmission");
        assertThat(updated.responsePayload()).doesNotContain("\"status\":\"Rejected\"");
    }

    @Test
    void processRestartRecoversUnpublishedRequestedCommand() {
        commandService.setCommandSender(failingSender());
        var command = commandService.requestStartTransaction(
                "STATION-TIMEOUT-01", 1, "RFID-RESTART", "51004", "timeout-restart-" + UUID.randomUUID());
        assertThat(command.status()).isEqualTo(CommandStatus.REQUESTED);

        commandService.setCommandSender(successfulSender());
        assertThat(dispatchRelay.recoverNext()).isTrue();
        assertThat(commandService.getCommand(command.id()).orElseThrow().status()).isEqualTo(CommandStatus.PENDING);
        assertThat(outbound).anyMatch(call -> call.contains(command.messageId()) && call.contains("RFID-RESTART"));
    }

    private void expire(UUID commandId) {
        StationCommandEntity entity = commandRepository.findById(commandId).orElseThrow();
        try {
            Field expiresAt = StationCommandEntity.class.getDeclaredField("expiresAt");
            expiresAt.setAccessible(true);
            expiresAt.set(entity, Instant.now().minusSeconds(5));
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException(exception);
        }
        commandRepository.saveAndFlush(entity);
    }

    private OcppCommandSender successfulSender() {
        return new OcppCommandSender() {
            @Override
            public boolean sendCall(String stationId, String messageId, String action, String payloadJson) {
                sendAttempts.incrementAndGet();
                outbound.add(messageId + ":" + payloadJson);
                return true;
            }

            @Override
            public boolean isStationConnected(String stationId) {
                return true;
            }
        };
    }

    private OcppCommandSender failingSender() {
        return new OcppCommandSender() {
            @Override
            public boolean sendCall(String stationId, String messageId, String action, String payloadJson) {
                sendAttempts.incrementAndGet();
                throw new IllegalStateException("connection dropped before the call was written");
            }

            @Override
            public boolean isStationConnected(String stationId) {
                return false;
            }
        };
    }
}
