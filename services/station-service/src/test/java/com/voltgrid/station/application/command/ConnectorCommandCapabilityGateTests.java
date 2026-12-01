package com.voltgrid.station.application.command;

import com.voltgrid.station.application.StationConnectorReader;
import com.voltgrid.station.domain.ConnectorStatus;
import com.voltgrid.station.domain.StationConnector;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import tools.jackson.databind.json.JsonMapper;

import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ConnectorCommandCapabilityGateTests {

    @Mock
    private StationConnectorReader connectorReader;

    private ConnectorCommandCapabilityGate gate;

    @BeforeEach
    void setUp() {
        gate = new ConnectorCommandCapabilityGate(connectorReader, JsonMapper.builder().build());
    }

    @Test
    void deniesWhenCapabilityUnknown() {
        when(connectorReader.findByStationId("STATION-1")).thenReturn(List.of(
                connector("STATION-1", 1, 1, null)
        ));

        assertThatThrownBy(() -> gate.assertAllowed(
                "STATION-1", 1, ConnectorCommandCapabilityGate.ACTION_REQUEST_START
        )).isInstanceOf(UnsupportedStationCommandException.class)
                .hasMessageContaining("not enabled");
    }

    @Test
    void allowsWhenExplicitlyListed() {
        when(connectorReader.findByStationId("STATION-1")).thenReturn(List.of(
                connector("STATION-1", 1, 1, "[\"RequestStartTransaction\",\"RequestStopTransaction\"]")
        ));

        assertThatCode(() -> gate.assertAllowed(
                "STATION-1", 1, ConnectorCommandCapabilityGate.ACTION_REQUEST_START
        )).doesNotThrowAnyException();
    }

    @Test
    void deniesWhenActionMissingFromAllowList() {
        when(connectorReader.findByStationId("STATION-1")).thenReturn(List.of(
                connector("STATION-1", 1, 1, "[\"RequestStopTransaction\"]")
        ));

        assertThatThrownBy(() -> gate.assertAllowed(
                "STATION-1", 1, ConnectorCommandCapabilityGate.ACTION_REQUEST_START
        )).isInstanceOf(UnsupportedStationCommandException.class);
    }

    @Test
    void scopesToEvseWhenProvided() {
        when(connectorReader.findByStationId("STATION-1")).thenReturn(List.of(
                connector("STATION-1", 1, 1, null),
                connector("STATION-1", 2, 1, "[\"RequestStartTransaction\"]")
        ));

        assertThatThrownBy(() -> gate.assertAllowed(
                "STATION-1", 1, ConnectorCommandCapabilityGate.ACTION_REQUEST_START
        )).isInstanceOf(UnsupportedStationCommandException.class);

        assertThatCode(() -> gate.assertAllowed(
                "STATION-1", 2, ConnectorCommandCapabilityGate.ACTION_REQUEST_START
        )).doesNotThrowAnyException();
    }

    private static StationConnector connector(
            String stationId,
            int evseId,
            int connectorId,
            String supportedCommandsJson
    ) {
        return new StationConnector(
                stationId,
                evseId,
                connectorId,
                ConnectorStatus.AVAILABLE,
                Instant.parse("2026-12-01T05:00:00Z"),
                null,
                null,
                null,
                null,
                supportedCommandsJson,
                "SIMULATOR",
                Instant.parse("2026-12-01T05:00:00Z"),
                1
        );
    }
}
