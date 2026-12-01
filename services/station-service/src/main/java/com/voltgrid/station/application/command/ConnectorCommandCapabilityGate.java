package com.voltgrid.station.application.command;

import com.voltgrid.station.application.StationConnectorReader;
import com.voltgrid.station.domain.StationConnector;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;

/**
 * OPS-01 product gate: unknown or missing supported_commands_json never enables remote commands.
 * Does not invent hardware capability; simulator fixtures must set an explicit allow-list.
 */
@Component
public class ConnectorCommandCapabilityGate {

    public static final String ACTION_REQUEST_START = "RequestStartTransaction";
    public static final String ACTION_REQUEST_STOP = "RequestStopTransaction";

    private final StationConnectorReader connectorReader;
    private final JsonMapper jsonMapper;

    public ConnectorCommandCapabilityGate(
            StationConnectorReader connectorReader,
            JsonMapper jsonMapper
    ) {
        this.connectorReader = connectorReader;
        this.jsonMapper = jsonMapper;
    }

    public void assertAllowed(String stationId, Integer evseId, String action) {
        if (action == null || action.isBlank()) {
            throw new UnsupportedStationCommandException("command action is required");
        }
        List<StationConnector> connectors = connectorReader.findByStationId(stationId);
        List<StationConnector> scoped = connectors.stream()
                .filter(connector -> evseId == null || evseId <= 0 || connector.evseId() == evseId)
                .toList();
        if (scoped.isEmpty()) {
            throw new UnsupportedStationCommandException(
                    "no connector capability found for station=" + stationId
                            + (evseId == null ? "" : " evse=" + evseId)
            );
        }
        boolean allowed = scoped.stream().anyMatch(connector -> supports(connector, action));
        if (!allowed) {
            throw new UnsupportedStationCommandException(
                    "action " + action + " is not enabled by verified connector capability"
            );
        }
    }

    boolean supports(StationConnector connector, String action) {
        String raw = connector.supportedCommandsJson();
        if (raw == null || raw.isBlank()) {
            return false;
        }
        try {
            JsonNode node = jsonMapper.readTree(raw);
            if (node == null || !node.isArray()) {
                return false;
            }
            for (JsonNode entry : node) {
                if (entry != null && entry.isString() && action.equals(entry.stringValue())) {
                    return true;
                }
            }
            return false;
        } catch (RuntimeException error) {
            return false;
        }
    }
}
