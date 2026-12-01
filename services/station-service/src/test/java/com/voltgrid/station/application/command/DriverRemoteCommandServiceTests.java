package com.voltgrid.station.application.command;

import com.voltgrid.station.application.StationConnectorReader;
import com.voltgrid.station.application.freshness.ConnectorStatusFreshnessEvaluator;
import com.voltgrid.station.domain.ConnectorStatus;
import com.voltgrid.station.domain.StationConnector;
import com.voltgrid.station.domain.command.DriverCommandDecision;
import com.voltgrid.station.domain.command.DriverCommandDisposition;
import com.voltgrid.station.domain.command.LiveHardwareDispatchMode;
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

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DriverRemoteCommandServiceTests {

    private static final Instant NOW = Instant.parse("2026-12-01T05:45:00Z");
    private static final String ALLOW =
            "[\"RequestStartTransaction\",\"RequestStopTransaction\"]";

    @Mock
    private StationConnectorReader connectorReader;

    private DriverRemoteCommandService service;

    @BeforeEach
    void setUp() {
        ConnectorCommandCapabilityGate gate =
                new ConnectorCommandCapabilityGate(connectorReader, JsonMapper.builder().build());
        ConnectorStatusFreshnessEvaluator freshness =
                new ConnectorStatusFreshnessEvaluator(600, 120);
        service = new DriverRemoteCommandService(
                gate,
                connectorReader,
                freshness,
                Clock.fixed(NOW, ZoneOffset.UTC)
        );
    }

    @Test
    void dispatchModeRemainsDisabled() {
        assertThat(service.dispatchMode()).isEqualTo(LiveHardwareDispatchMode.DISABLED);
    }

    @Test
    void startDeniesInvalidTargetWithoutDispatch() {
        DriverCommandDecision decision = service.requestStart(" ", 0, "driver-1", "idem-1");

        assertThat(decision.disposition()).isEqualTo(DriverCommandDisposition.DENIED_INVALID_TARGET);
        assertThat(decision.dispatched()).isFalse();
        assertThat(decision.commandId()).isNull();
    }

    @Test
    void startDeniesMissingOwnership() {
        DriverCommandDecision decision = service.requestStart("STATION-1", 1, "  ", "idem-1");

        assertThat(decision.disposition()).isEqualTo(DriverCommandDisposition.DENIED_MISSING_OWNERSHIP);
        assertThat(decision.dispatched()).isFalse();
    }

    @Test
    void startDeniesMissingIdempotencyKey() {
        DriverCommandDecision decision = service.requestStart("STATION-1", 1, "driver-1", null);

        assertThat(decision.disposition()).isEqualTo(DriverCommandDisposition.DENIED_MISSING_IDEMPOTENCY_KEY);
        assertThat(decision.dispatched()).isFalse();
    }

    @Test
    void startDeniesUnsupportedCapability() {
        when(connectorReader.findByStationId("STATION-1")).thenReturn(List.of(
                connector("STATION-1", 1, ConnectorStatus.AVAILABLE, NOW.minusSeconds(30), null)
        ));

        DriverCommandDecision decision = service.requestStart("STATION-1", 1, "driver-1", "idem-1");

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

        DriverCommandDecision decision = service.requestStart("STATION-1", 1, "driver-1", "idem-1");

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

        DriverCommandDecision decision = service.requestStart("STATION-1", 1, "driver-1", "idem-1");

        assertThat(decision.disposition()).isEqualTo(DriverCommandDisposition.DENIED_NOT_DEFINITIVELY_AVAILABLE);
        assertThat(decision.dispatched()).isFalse();
    }

    @Test
    void startDeniesLiveHardwareWhenOtherwiseEligible() {
        when(connectorReader.findByStationId("STATION-1")).thenReturn(List.of(
                connector(
                        "STATION-1",
                        1,
                        ConnectorStatus.AVAILABLE,
                        NOW.minusSeconds(30),
                        ALLOW
                )
        ));

        DriverCommandDecision decision = service.requestStart("STATION-1", 1, "driver-1", "idem-start");

        assertThat(decision.disposition()).isEqualTo(DriverCommandDisposition.DENIED_LIVE_HARDWARE_DISABLED);
        assertThat(decision.dispatchMode()).isEqualTo(LiveHardwareDispatchMode.DISABLED);
        assertThat(decision.dispatched()).isFalse();
        assertThat(decision.commandId()).isNull();
        assertThat(decision.action()).isEqualTo(ConnectorCommandCapabilityGate.ACTION_REQUEST_START);
        assertThat(decision.idempotencyKey()).isEqualTo("idem-start");
    }

    @Test
    void stopDeniesForeignOrMissingSession() {
        DriverCommandDecision decision = service.requestStop("STATION-1", " ", "driver-1", "idem-stop");

        assertThat(decision.disposition()).isEqualTo(DriverCommandDisposition.DENIED_FOREIGN_OR_MISSING_SESSION);
        assertThat(decision.dispatched()).isFalse();
    }

    @Test
    void stopDeniesLiveHardwareWhenCapableAndOwned() {
        when(connectorReader.findByStationId("STATION-1")).thenReturn(List.of(
                connector(
                        "STATION-1",
                        1,
                        ConnectorStatus.OCCUPIED,
                        NOW.minusSeconds(30),
                        ALLOW
                )
        ));

        DriverCommandDecision decision = service.requestStop(
                "STATION-1", "txn-owned-1", "driver-1", "idem-stop"
        );

        assertThat(decision.disposition()).isEqualTo(DriverCommandDisposition.DENIED_LIVE_HARDWARE_DISABLED);
        assertThat(decision.dispatched()).isFalse();
        assertThat(decision.detail()).contains("txn-owned-1");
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
