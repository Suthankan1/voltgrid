package com.voltgrid.station.application.command;

import com.voltgrid.station.application.StationConnectorReader;
import com.voltgrid.station.application.freshness.ConnectorStatusFreshnessEvaluator;
import com.voltgrid.station.domain.CommandStatus;
import com.voltgrid.station.domain.ConnectorStatus;
import com.voltgrid.station.domain.StationCommand;
import com.voltgrid.station.domain.StationConnector;
import com.voltgrid.station.domain.command.DriverCommandDecision;
import com.voltgrid.station.domain.command.DriverCommandDisposition;
import com.voltgrid.station.domain.command.LiveHardwareDispatchMode;
import com.voltgrid.station.infrastructure.persistence.jpa.DriverSessionOwnershipJpaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import tools.jackson.databind.json.JsonMapper;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DriverRemoteCommandServiceTests {

    private static final Instant NOW = Instant.parse("2026-12-01T05:45:00Z");
    private static final String ALLOW =
            "[\"RequestStartTransaction\",\"RequestStopTransaction\"]";

    @Mock
    private StationConnectorReader connectorReader;

    @Mock
    private RemoteStationCommandService remoteStationCommandService;

    @Mock
    private DriverSessionOwnershipJpaRepository sessionOwnership;

    private ConnectorCommandCapabilityGate gate;
    private ConnectorStatusFreshnessEvaluator freshness;

    @BeforeEach
    void setUp() {
        gate = new ConnectorCommandCapabilityGate(connectorReader, JsonMapper.builder().build());
        freshness = new ConnectorStatusFreshnessEvaluator(600, 120);
    }

    private DriverRemoteCommandService service(LiveHardwareDispatchMode mode) {
        return new DriverRemoteCommandService(
                gate,
                connectorReader,
                freshness,
                Clock.fixed(NOW, ZoneOffset.UTC),
                remoteStationCommandService,
                sessionOwnership,
                mode
        );
    }

    @Test
    void productionDefaultDispatchModeConstantRemainsDisabled() {
        assertThat(DriverRemoteCommandService.DISPATCH_MODE).isEqualTo(LiveHardwareDispatchMode.DISABLED);
        assertThat(service(LiveHardwareDispatchMode.DISABLED).dispatchMode())
                .isEqualTo(LiveHardwareDispatchMode.DISABLED);
    }

    @Test
    void startDeniesInvalidTargetWithoutDispatch() {
        DriverCommandDecision decision = service(LiveHardwareDispatchMode.DISABLED)
                .requestStart(" ", 0, "driver-1", "idem-1");

        assertThat(decision.disposition()).isEqualTo(DriverCommandDisposition.DENIED_INVALID_TARGET);
        assertThat(decision.dispatched()).isFalse();
        assertThat(decision.commandId()).isNull();
        verify(remoteStationCommandService, never())
                .requestStartTransaction(anyString(), anyInt(), anyString(), anyString(), anyString());
    }

    @Test
    void startDeniesMissingOwnership() {
        DriverCommandDecision decision = service(LiveHardwareDispatchMode.DISABLED)
                .requestStart("STATION-1", 1, "  ", "idem-1");

        assertThat(decision.disposition()).isEqualTo(DriverCommandDisposition.DENIED_MISSING_OWNERSHIP);
        assertThat(decision.dispatched()).isFalse();
    }

    @Test
    void startDeniesMissingIdempotencyKey() {
        DriverCommandDecision decision = service(LiveHardwareDispatchMode.DISABLED)
                .requestStart("STATION-1", 1, "driver-1", null);

        assertThat(decision.disposition()).isEqualTo(DriverCommandDisposition.DENIED_MISSING_IDEMPOTENCY_KEY);
        assertThat(decision.dispatched()).isFalse();
    }

    @Test
    void startDeniesUnsupportedCapability() {
        when(connectorReader.findByStationId("STATION-1")).thenReturn(List.of(
                connector("STATION-1", 1, ConnectorStatus.AVAILABLE, NOW.minusSeconds(30), null)
        ));

        DriverCommandDecision decision = service(LiveHardwareDispatchMode.DISABLED)
                .requestStart("STATION-1", 1, "driver-1", "idem-1");

        assertThat(decision.disposition()).isEqualTo(DriverCommandDisposition.DENIED_UNSUPPORTED_CAPABILITY);
        assertThat(decision.dispatched()).isFalse();
    }

    @Test
    void startDeniesStaleStatusEvenWhenCapable() {
        when(connectorReader.findByStationId("STATION-1")).thenReturn(List.of(
                connector(
                        "STATION-1",
                        1,
                        ConnectorStatus.AVAILABLE,
                        NOW.minusSeconds(601),
                        ALLOW
                )
        ));

        DriverCommandDecision decision = service(LiveHardwareDispatchMode.DISABLED)
                .requestStart("STATION-1", 1, "driver-1", "idem-1");

        assertThat(decision.disposition()).isEqualTo(DriverCommandDisposition.DENIED_STALE_OR_UNKNOWN_STATUS);
        assertThat(decision.dispatched()).isFalse();
    }

    @Test
    void startDeniesOccupiedConnector() {
        when(connectorReader.findByStationId("STATION-1")).thenReturn(List.of(
                connector(
                        "STATION-1",
                        1,
                        ConnectorStatus.OCCUPIED,
                        NOW.minusSeconds(30),
                        ALLOW
                )
        ));

        DriverCommandDecision decision = service(LiveHardwareDispatchMode.DISABLED)
                .requestStart("STATION-1", 1, "driver-1", "idem-1");

        assertThat(decision.disposition()).isEqualTo(DriverCommandDisposition.DENIED_NOT_DEFINITIVELY_AVAILABLE);
        assertThat(decision.dispatched()).isFalse();
    }

    @Test
    void startDeniesLiveHardwareWhenOtherwiseEligibleAndDisabled() {
        when(connectorReader.findByStationId("STATION-1")).thenReturn(List.of(
                connector(
                        "STATION-1",
                        1,
                        ConnectorStatus.AVAILABLE,
                        NOW.minusSeconds(30),
                        ALLOW
                )
        ));

        DriverCommandDecision decision = service(LiveHardwareDispatchMode.DISABLED)
                .requestStart("STATION-1", 1, "driver-1", "idem-start");

        assertThat(decision.disposition()).isEqualTo(DriverCommandDisposition.DENIED_LIVE_HARDWARE_DISABLED);
        assertThat(decision.dispatchMode()).isEqualTo(LiveHardwareDispatchMode.DISABLED);
        assertThat(decision.dispatched()).isFalse();
        assertThat(decision.commandId()).isNull();
        assertThat(decision.action()).isEqualTo(ConnectorCommandCapabilityGate.ACTION_REQUEST_START);
        assertThat(decision.idempotencyKey()).isEqualTo("idem-start");
        verify(remoteStationCommandService, never())
                .requestStartTransaction(anyString(), anyInt(), anyString(), anyString(), anyString());
    }

    @Test
    void startAcceptsSimulatorDispatchWhenEligible() {
        when(connectorReader.findByStationId("STATION-1")).thenReturn(List.of(
                connector(
                        "STATION-1",
                        1,
                        ConnectorStatus.AVAILABLE,
                        NOW.minusSeconds(30),
                        ALLOW
                )
        ));
        UUID commandId = UUID.fromString("11111111-1111-1111-1111-111111111111");
        when(remoteStationCommandService.requestStartTransaction(
                eq("STATION-1"),
                eq(1),
                eq("driver-1"),
                isNull(),
                eq("idem-sim")
        )).thenReturn(stationCommand(commandId));

        DriverCommandDecision decision = service(LiveHardwareDispatchMode.SIMULATOR)
                .requestStart("STATION-1", 1, "driver-1", "idem-sim");

        assertThat(decision.disposition()).isEqualTo(DriverCommandDisposition.ACCEPTED_FOR_DISPATCH);
        assertThat(decision.dispatchMode()).isEqualTo(LiveHardwareDispatchMode.SIMULATOR);
        assertThat(decision.dispatched()).isTrue();
        assertThat(decision.commandId()).isEqualTo(commandId);
        assertThat(decision.detail()).contains("SIMULATOR");
        verify(remoteStationCommandService).requestStartTransaction(
                "STATION-1", 1, "driver-1", null, "idem-sim"
        );
    }

    @Test
    void simulatorStillDeniesInvalidTargetWithoutDispatch() {
        DriverCommandDecision decision = service(LiveHardwareDispatchMode.SIMULATOR)
                .requestStart(" ", 0, "driver-1", "idem-1");

        assertThat(decision.disposition()).isEqualTo(DriverCommandDisposition.DENIED_INVALID_TARGET);
        assertThat(decision.dispatched()).isFalse();
        verify(remoteStationCommandService, never())
                .requestStartTransaction(anyString(), anyInt(), anyString(), anyString(), anyString());
    }

    @Test
    void stopDeniesForeignOrMissingSession() {
        DriverCommandDecision decision = service(LiveHardwareDispatchMode.DISABLED)
                .requestStop("org-1", "STATION-1", " ", "driver-1", "idem-stop");

        assertThat(decision.disposition()).isEqualTo(DriverCommandDisposition.DENIED_FOREIGN_OR_MISSING_SESSION);
        assertThat(decision.dispatched()).isFalse();
    }

    @Test
    void stopDeniesLiveHardwareWhenCapableAndOwnedAndDisabled() {
        when(connectorReader.findByStationId("STATION-1")).thenReturn(List.of(
                connector(
                        "STATION-1",
                        1,
                        ConnectorStatus.OCCUPIED,
                        NOW.minusSeconds(30),
                        ALLOW
                )
        ));

        DriverCommandDecision decision = service(LiveHardwareDispatchMode.DISABLED)
                .requestStop("org-1", "STATION-1", "txn-owned-1", "driver-1", "idem-stop");

        assertThat(decision.disposition()).isEqualTo(DriverCommandDisposition.DENIED_LIVE_HARDWARE_DISABLED);
        assertThat(decision.dispatched()).isFalse();
        assertThat(decision.detail()).contains("txn-owned-1");
        verify(remoteStationCommandService, never())
                .requestStopTransaction(anyString(), anyString(), anyString());
    }

    @Test
    void simulatorStopDeniesForeignSessionBeforeDispatch() {
        when(connectorReader.findByStationId("STATION-1")).thenReturn(List.of(
                connector("STATION-1", 1, ConnectorStatus.AVAILABLE, NOW.minusSeconds(30), ALLOW)
        ));

        DriverCommandDecision decision = service(LiveHardwareDispatchMode.SIMULATOR)
                .requestStop("org-1", "STATION-1", "foreign-session", "driver-1", "idem-stop");

        assertThat(decision.disposition()).isEqualTo(DriverCommandDisposition.DENIED_FOREIGN_OR_MISSING_SESSION);
        assertThat(decision.dispatched()).isFalse();
        verify(sessionOwnership).existsByOrganizationIdAndStationIdAndTransactionIdAndDriverSubjectId(
                "org-1", "STATION-1", "foreign-session", "driver-1");
        verify(remoteStationCommandService, never()).requestStopTransaction(anyString(), anyString(), anyString());
    }

    @Test
    void stopAcceptsSimulatorDispatchWhenCapableAndOwned() {
        when(connectorReader.findByStationId("STATION-1")).thenReturn(List.of(
                connector(
                        "STATION-1",
                        1,
                        ConnectorStatus.OCCUPIED,
                        NOW.minusSeconds(30),
                        ALLOW
                )
        ));
        UUID commandId = UUID.fromString("22222222-2222-2222-2222-222222222222");
        when(sessionOwnership.existsByOrganizationIdAndStationIdAndTransactionIdAndDriverSubjectId(
                "org-1", "STATION-1", "txn-owned-1", "driver-1")).thenReturn(true);
        when(remoteStationCommandService.requestStopTransaction(
                eq("STATION-1"),
                eq("txn-owned-1"),
                eq("idem-stop-sim")
        )).thenReturn(stationCommand(commandId));

        DriverCommandDecision decision = service(LiveHardwareDispatchMode.SIMULATOR)
                .requestStop("org-1", "STATION-1", "txn-owned-1", "driver-1", "idem-stop-sim");

        assertThat(decision.disposition()).isEqualTo(DriverCommandDisposition.ACCEPTED_FOR_DISPATCH);
        assertThat(decision.dispatchMode()).isEqualTo(LiveHardwareDispatchMode.SIMULATOR);
        assertThat(decision.dispatched()).isTrue();
        assertThat(decision.commandId()).isEqualTo(commandId);
        verify(remoteStationCommandService).requestStopTransaction(
                "STATION-1", "txn-owned-1", "idem-stop-sim"
        );
    }

    private static StationCommand stationCommand(UUID id) {
        return new StationCommand(
                id,
                "STATION-1",
                "msg-" + id,
                "RequestStartTransaction",
                CommandStatus.REQUESTED,
                "idem",
                "{}",
                null,
                null,
                NOW,
                NOW.plusSeconds(60),
                null,
                null
        );
    }

    private static StationConnector connector(
            String stationId,
            int evseId,
            ConnectorStatus status,
            Instant statusUpdatedAt,
            String supportedCommandsJson
    ) {
        return new StationConnector(
                stationId,
                evseId,
                1,
                status,
                statusUpdatedAt,
                "CCS2",
                "DC",
                null,
                null,
                supportedCommandsJson,
                "SIMULATOR",
                statusUpdatedAt,
                1
        );
    }
}
