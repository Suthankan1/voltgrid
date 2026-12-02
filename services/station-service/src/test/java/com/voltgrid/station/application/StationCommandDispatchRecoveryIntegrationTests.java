package com.voltgrid.station.application;

import com.voltgrid.station.domain.CommandStatus;
import com.voltgrid.station.domain.StationStatus;
import com.voltgrid.station.infrastructure.persistence.jpa.ChargingStationEntity;
import com.voltgrid.station.infrastructure.persistence.jpa.ChargingStationJpaRepository;
import com.voltgrid.station.infrastructure.persistence.jpa.StationCommandDispatchRepository;
import com.voltgrid.station.infrastructure.persistence.jpa.StationCommandJpaRepository;
import com.voltgrid.station.support.PostgresTestConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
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
class StationCommandDispatchRecoveryIntegrationTests {

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private StationCommandService commandService;

    @Autowired
    private StationCommandDispatchRelay dispatchRelay;

    @Autowired
    private StationCommandDispatchRepository dispatchRepository;

    @Autowired
    private ChargingStationJpaRepository stationRepository;

    @Autowired
    private StationCommandJpaRepository commandRepository;

    @Autowired
    private CommandDispatchSealer sealer;

    @MockitoBean
    private AuthorizationClient authorizationClient;

    private final List<String> outbound = new CopyOnWriteArrayList<>();
    private final AtomicInteger sendAttempts = new AtomicInteger();

    @BeforeEach
    void setup() {
        stationRepository.save(new ChargingStationEntity(
                "STATION-DISPATCH-01", "Dispatch station", StationStatus.ONLINE, null, "org_voltgrid_default", null));
        when(authorizationClient.authorize(anyString(), anyString())).thenReturn(
                new AuthorizationResult(AuthorizationOutcome.ACCEPTED, AuthorizationReasonCode.ALLOWED));
        sendAttempts.set(0);
        outbound.clear();
        commandService.setCommandSender(successfulSender());
    }

    @Test
    void recoversCommittedStartAfterDispatchFailureWithoutStoringRawToken() {
        String token = "RFID-RECOVER-1";
        commandService.setCommandSender(failingSender());

        var command = commandService.requestStartTransaction(
                "STATION-DISPATCH-01", 1, token, "41001", "recover-" + UUID.randomUUID());

        assertThat(command.status()).isEqualTo(CommandStatus.REQUESTED);
        assertThat(sendAttempts.get()).isEqualTo(1);
        var dispatch = dispatchRepository.findById(command.id()).orElseThrow();
        assertThat(dispatch.getPublishedAt()).isNull();
        assertThat(dispatch.getSealedPayload()).doesNotContain(token);
        assertThat(sealer.open(dispatch.getSealedPayload())).contains(token);
        assertThat(command.payload()).doesNotContain(token);
        assertThat(commandRepository.findById(command.id()).orElseThrow().getOrganizationId())
                .isEqualTo("org_voltgrid_default");

        commandService.setCommandSender(successfulSender());
        assertThat(dispatchRelay.recoverNext()).isTrue();

        var recovered = commandService.getCommand(command.id()).orElseThrow();
        assertThat(recovered.status()).isEqualTo(CommandStatus.PENDING);
        assertThat(outbound).anyMatch(call -> call.contains(token) && call.contains(command.messageId()));
        var published = dispatchRepository.findById(command.id()).orElseThrow();
        assertThat(published.getPublishedAt()).isNotNull();
        assertThat(published.getSealedPayload()).doesNotContain(token);
    }

    @Test
    void scheduledPollsRespectTheStoredRetryTimeAndKeepTheAttemptLimit() {
        commandService.setCommandSender(failingSender());
        var command = commandService.requestStartTransaction(
                "STATION-DISPATCH-01", 1, "test-retry-token", "41009", "backoff-" + UUID.randomUUID());
        assertThat(command.status()).isEqualTo(CommandStatus.REQUESTED);
        assertThat(jdbc.queryForObject("""
                SELECT next_scheduled_attempt_at > created_at
                FROM station_command_dispatches WHERE command_id = ?
                """, Boolean.class, command.id())).isTrue();

        // Control eligibility in PostgreSQL so slow CI runners exercise the same ordering.
        jdbc.update("""
                UPDATE station_command_dispatches SET next_scheduled_attempt_at = NOW() + INTERVAL '1 day'
                WHERE command_id = ?
                """, command.id());
        dispatchRelay.recoverNextScheduled();
        assertThat(dispatchRepository.findById(command.id()).orElseThrow().getAttempts()).isEqualTo(1);

        for (int attempts = 2; attempts <= 3; attempts++) {
            jdbc.update("""
                    UPDATE station_command_dispatches SET next_scheduled_attempt_at = NOW() - INTERVAL '1 second'
                    WHERE command_id = ?
                    """, command.id());
            assertThat(dispatchRelay.recoverNextScheduled()).isTrue();
            assertThat(dispatchRepository.findById(command.id()).orElseThrow().getAttempts()).isEqualTo(attempts);
        }
        assertThat(commandService.getCommand(command.id()).orElseThrow().status()).isEqualTo(CommandStatus.UNCERTAIN);
        assertThat(dispatchRepository.findById(command.id()).orElseThrow().getPublishedAt()).isNotNull();
    }

    @Test
    void doesNotRetryRevokedTokenAfterFailedDispatch() {
        AtomicInteger decisions = new AtomicInteger();
        when(authorizationClient.authorize(anyString(), anyString())).thenAnswer(invocation -> {
            if (decisions.incrementAndGet() == 1) {
                return new AuthorizationResult(AuthorizationOutcome.ACCEPTED, AuthorizationReasonCode.ALLOWED);
            }
            return new AuthorizationResult(AuthorizationOutcome.REJECTED, AuthorizationReasonCode.INACTIVE_TOKEN);
        });
        commandService.setCommandSender(failingSender());
        var command = commandService.requestStartTransaction(
                "STATION-DISPATCH-01", 1, "RFID-REVOKE-1", "41002", "revoke-" + UUID.randomUUID());
        assertThat(command.status()).isEqualTo(CommandStatus.REQUESTED);

        int attemptsBeforeRecovery = sendAttempts.get();
        assertThat(dispatchRelay.recoverNext()).isTrue();

        assertThat(sendAttempts.get()).isEqualTo(attemptsBeforeRecovery);
        var rejected = commandService.getCommand(command.id()).orElseThrow();
        assertThat(rejected.status()).isEqualTo(CommandStatus.REJECTED);
        assertThat(rejected.responsePayload()).contains("INACTIVE_TOKEN");
        assertThat(rejected.responsePayload()).doesNotContain("RFID-REVOKE-1");
        assertThat(dispatchRepository.findById(command.id()).orElseThrow().getSealedPayload()).isEmpty();
    }

    @Test
    void treatsFalseSendResultAsUncertainDelivery() {
        commandService.setCommandSender(new OcppCommandSender() {
            @Override
            public boolean sendCall(String stationId, String messageId, String action, String payloadJson) {
                sendAttempts.incrementAndGet();
                return false;
            }

            @Override
            public boolean isStationConnected(String stationId) {
                return false;
            }
        });

        var command = commandService.requestStartTransaction(
                "STATION-DISPATCH-01", 1, "RFID-FALSE-SEND", "41008", "false-send-" + UUID.randomUUID());

        assertThat(sendAttempts.get()).isEqualTo(1);
        assertThat(command.status()).isEqualTo(CommandStatus.UNCERTAIN);
        assertThat(command.responsePayload()).contains("Uncertain");
        assertThat(command.responsePayload()).contains("ambiguous");
        assertThat(command.responsePayload()).doesNotContain("\"status\":\"Rejected\"");
    }

    @Test
    void defersUncertainWhenPeerHoldsActiveSessionGeneration() {
        // ONLINE + connectionGeneration>0 with no local session ⇒ claim released for peer drain
        // (process-local activeSessionMap). Must not poison as UNCERTAIN.
        stationRepository.save(new ChargingStationEntity(
                "STATION-PEER-SESS-01",
                "Peer session station",
                StationStatus.ONLINE,
                null,
                "org_voltgrid_default",
                null,
                7L,
                1L
        ));
        commandService.setCommandSender(new OcppCommandSender() {
            @Override
            public boolean sendCall(String stationId, String messageId, String action, String payloadJson) {
                sendAttempts.incrementAndGet();
                return false;
            }

            @Override
            public boolean isStationConnected(String stationId) {
                return false;
            }
        });

        var command = commandService.requestStartTransaction(
                "STATION-PEER-SESS-01", 1, "RFID-PEER-1", "41009", "peer-sess-" + UUID.randomUUID());

        assertThat(sendAttempts.get()).isEqualTo(1);
        assertThat(command.status()).isEqualTo(CommandStatus.REQUESTED);
        var dispatch = dispatchRepository.findById(command.id()).orElseThrow();
        assertThat(dispatch.getPublishedAt()).isNull();
        assertThat(dispatch.getClaimOwner()).isNull();
        assertThat(dispatch.getAttempts()).isEqualTo(1);
        assertThat(dispatch.getLastError()).isEqualTo("no_local_session");

        // Peer replica with a local session can finish the recoverable row.
        commandService.setCommandSender(successfulSender());
        assertThat(dispatchRelay.recoverNext()).isTrue();
        assertThat(commandService.getCommand(command.id()).orElseThrow().status())
                .isEqualTo(CommandStatus.PENDING);
    }

    @Test
    void rejectsRevokedTokenBeforeTransmission() {
        when(authorizationClient.authorize(anyString(), anyString())).thenReturn(
                new AuthorizationResult(AuthorizationOutcome.REJECTED, AuthorizationReasonCode.UNKNOWN_TOKEN));

        var command = commandService.requestStartTransaction(
                "STATION-DISPATCH-01", 1, "RFID-UNKNOWN-1", "41003", "unknown-" + UUID.randomUUID());

        assertThat(command.status()).isEqualTo(CommandStatus.REJECTED);
        assertThat(sendAttempts.get()).isZero();
        assertThat(outbound).isEmpty();
        assertThat(command.payload()).doesNotContain("RFID-UNKNOWN-1");
    }

    @Test
    void treatsSameIdempotencyKeyAndTokenAsOneCommand() {
        String key = "same-payload-" + UUID.randomUUID();
        var first = commandService.requestStartTransaction("STATION-DISPATCH-01", 4, "RFID-SAME", null, key);
        var second = commandService.requestStartTransaction("STATION-DISPATCH-01", 4, "RFID-SAME", null, key);

        assertThat(second.id()).isEqualTo(first.id());
        assertThat(second.remoteStartId()).isEqualTo(first.remoteStartId());
        assertThat(outbound).hasSize(1);

        assertThatThrownBy(() -> commandService.requestStartTransaction(
                "STATION-DISPATCH-01", 4, "RFID-OTHER", null, key))
                .isInstanceOf(ConflictingCommandException.class)
                .hasMessageContaining("Conflicting idToken");
    }

    @Test
    void rejectsASecondOpenCommandWithTheSameRemoteStartId() {
        commandService.requestStartTransaction(
                "STATION-DISPATCH-01", 1, "RFID-A", "41004", "remote-a-" + UUID.randomUUID());

        assertThatThrownBy(() -> commandService.requestStartTransaction(
                "STATION-DISPATCH-01", 2, "RFID-B", "41004", "remote-b-" + UUID.randomUUID()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("already active");
    }

    @Test
    void concurrentDuplicateStartUsesOneCommand() throws Exception {
        String key = "concurrent-" + UUID.randomUUID();
        ExecutorService executor = Executors.newFixedThreadPool(2);
        CyclicBarrier barrier = new CyclicBarrier(2);
        Callable<com.voltgrid.station.domain.StationCommand> request = () -> {
            barrier.await();
            return commandService.requestStartTransaction(
                    "STATION-DISPATCH-01", 6, "RFID-CONCURRENT", "41006", key);
        };
        try {
            Future<com.voltgrid.station.domain.StationCommand> first = executor.submit(request);
            Future<com.voltgrid.station.domain.StationCommand> second = executor.submit(request);
            assertThat(first.get().id()).isEqualTo(second.get().id());
            assertThat(outbound).hasSize(1);
        } finally {
            executor.shutdownNow();
        }
    }

    @Test
    void concurrentRecoverySendsAFailedCommandOnce() throws Exception {
        commandService.setCommandSender(failingSender());
        var command = commandService.requestStartTransaction(
                "STATION-DISPATCH-01", 7, "RFID-ONCE", "41007", "once-" + UUID.randomUUID());
        assertThat(command.status()).isEqualTo(CommandStatus.REQUESTED);

        AtomicInteger recoverySends = new AtomicInteger();
        commandService.setCommandSender(new OcppCommandSender() {
            @Override
            public boolean sendCall(String stationId, String messageId, String action, String payloadJson) {
                recoverySends.incrementAndGet();
                outbound.add(messageId);
                return true;
            }

            @Override
            public boolean isStationConnected(String stationId) {
                return true;
            }
        });

        ExecutorService executor = Executors.newFixedThreadPool(2);
        try {
            Future<?> first = executor.submit(() -> dispatchRelay.dispatch(command.id()));
            Future<?> second = executor.submit(() -> dispatchRelay.dispatch(command.id()));
            first.get();
            second.get();
            assertThat(recoverySends.get()).isEqualTo(1);
        } finally {
            executor.shutdownNow();
        }
        assertThat(commandService.getCommand(command.id()).orElseThrow().status()).isEqualTo(CommandStatus.PENDING);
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
