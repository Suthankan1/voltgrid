/**
 * OPS-01 operator UI policy: capability-gated remote start/stop presentation.
 * Unknown / missing supported_commands_json never enables commands.
 * Stale or non-definitive availability is never treated as startable.
 */

export const ACTION_REQUEST_START = "RequestStartTransaction";
export const ACTION_REQUEST_STOP = "RequestStopTransaction";

export type RemoteCommandDecision = {
  allowed: boolean;
  reason: string;
};

export type RemoteCommandConnectorView = {
  evseId: number;
  connectorId: number;
  status: string;
  supportedCommandsJson?: string | null;
  definitivelyAvailable?: boolean | null;
  statusFreshness?: string | null;
};

export function parseSupportedCommands(
  raw: string | null | undefined,
): ReadonlySet<string> {
  if (raw == null || raw.trim() === "") {
    return new Set();
  }
  try {
    const parsed = JSON.parse(raw) as unknown;
    if (!Array.isArray(parsed)) {
      return new Set();
    }
    const actions = new Set<string>();
    for (const entry of parsed) {
      if (typeof entry === "string" && entry.trim() !== "") {
        actions.add(entry);
      }
    }
    return actions;
  } catch {
    return new Set();
  }
}

export function connectorSupportsAction(
  connector: RemoteCommandConnectorView,
  action: string,
): boolean {
  return parseSupportedCommands(connector.supportedCommandsJson).has(action);
}

export function evaluateRemoteStart(input: {
  stationOnline: boolean;
  connector: RemoteCommandConnectorView;
}): RemoteCommandDecision {
  if (!input.stationOnline) {
    return {
      allowed: false,
      reason: "Station is offline — remote start is unavailable until connectivity is restored.",
    };
  }
  if (!connectorSupportsAction(input.connector, ACTION_REQUEST_START)) {
    return {
      allowed: false,
      reason:
        "Remote start is not enabled for this connector (unknown or missing verified capability).",
    };
  }
  if (input.connector.status !== "AVAILABLE") {
    return {
      allowed: false,
      reason: `Connector status is ${input.connector.status}; remote start requires AVAILABLE.`,
    };
  }
  if (input.connector.definitivelyAvailable === false) {
    return {
      allowed: false,
      reason:
        "Connector availability is not definitive (stale or unknown freshness) — remote start withheld.",
    };
  }
  if (
    typeof input.connector.statusFreshness === "string" &&
    input.connector.statusFreshness !== "" &&
    input.connector.statusFreshness !== "FRESH"
  ) {
    return {
      allowed: false,
      reason: `Connector status freshness is ${input.connector.statusFreshness}; remote start requires FRESH.`,
    };
  }
  return {
    allowed: true,
    reason: "Capability-gated remote start is available for this connector.",
  };
}

export function evaluateRemoteStop(input: {
  stationOnline: boolean;
  connectors: readonly RemoteCommandConnectorView[];
  hasActiveSession: boolean;
}): RemoteCommandDecision {
  if (!input.stationOnline) {
    return {
      allowed: false,
      reason: "Station is offline — remote stop is unavailable until connectivity is restored.",
    };
  }
  if (!input.hasActiveSession) {
    return {
      allowed: false,
      reason: "No active charging session is available to stop.",
    };
  }
  const stopCapable = input.connectors.some(connector =>
    connectorSupportsAction(connector, ACTION_REQUEST_STOP),
  );
  if (!stopCapable) {
    return {
      allowed: false,
      reason:
        "Remote stop is not enabled for this station (unknown or missing verified capability).",
    };
  }
  return {
    allowed: true,
    reason: "Capability-gated remote stop is available for an active session.",
  };
}

export function listStartEligibleConnectors(input: {
  stationOnline: boolean;
  connectors: readonly RemoteCommandConnectorView[];
}): Array<RemoteCommandConnectorView & { decision: RemoteCommandDecision }> {
  return input.connectors.map(connector => ({
    ...connector,
    decision: evaluateRemoteStart({
      stationOnline: input.stationOnline,
      connector,
    }),
  }));
}
