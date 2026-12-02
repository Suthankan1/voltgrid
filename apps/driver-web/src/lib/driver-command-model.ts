import {
  interpretDriverCommandDecision,
  maySubmitLiveRemoteCommand,
  type DriverCommandDecisionPayload,
} from "./driver-command-policy";
import { DriverFeatureGates } from "./driver-feature-gates";

export type DriverCommandPresentation = {
  title: string;
  liveActionsAllowed: false;
  liveRemoteStartStopGate: false;
  mayObserveAsLive: false;
  mayObserveAsSimulator: boolean;
  disposition: string;
  dispatchMode: string;
  action: string;
  stationId: string | null;
  evseId: number | null;
  commandId: string | null;
  detail: string;
  messageKey: string;
  statusTone: "denied" | "simulator" | "blocked";
  headline: string;
};

export type DriverCommandChromeModel = {
  title: "Remote start/stop";
  liveActionsAllowed: false;
  liveRemoteStartStopGate: false;
  maySubmitLive: false;
  evaluateHint: string;
  defaults: {
    stationId: string;
    evseId: number;
    ownedSessionTransactionId: string;
  };
};

function envTrim(name: string): string {
  return typeof process !== "undefined" && process.env?.[name]
    ? process.env[name]!.trim()
    : "";
}

function parseEvse(raw: string): number {
  const n = Number.parseInt(raw, 10);
  return Number.isFinite(n) && n > 0 ? n : 1;
}

/**
 * Static chrome for the DRV-04 evaluate panel. Live submit stays blocked;
 * GraphQL evaluate may still run so the server can return DISABLED or SIMULATOR.
 */
export function buildDriverCommandChromeModel(input?: {
  stationId?: string | null;
  evseId?: number | null;
  ownedSessionTransactionId?: string | null;
}): DriverCommandChromeModel {
  void DriverFeatureGates;
  void maySubmitLiveRemoteCommand;
  const stationId =
    (typeof input?.stationId === "string" ? input.stationId.trim() : "") ||
    envTrim("DRIVER_SESSION_STATION_ID") ||
    envTrim("DRIVER_COMMAND_STATION_ID");
  const ownedSessionTransactionId =
    (typeof input?.ownedSessionTransactionId === "string"
      ? input.ownedSessionTransactionId.trim()
      : "") ||
    envTrim("DRIVER_SESSION_TRANSACTION_ID") ||
    envTrim("DRIVER_COMMAND_TRANSACTION_ID");
  const evseId =
    typeof input?.evseId === "number" && input.evseId > 0
      ? input.evseId
      : parseEvse(envTrim("DRIVER_COMMAND_EVSE_ID"));

  return {
    title: "Remote start/stop",
    liveActionsAllowed: false,
    liveRemoteStartStopGate: false,
    maySubmitLive: false,
    evaluateHint:
      "Evaluate calls Station GraphQL. Production stays DISABLED (DENIED_LIVE_HARDWARE_DISABLED). SIMULATOR ACCEPTED is sandbox observe only — never a physical LIVE claim. CommercialActivationGate stays unwired.",
    defaults: {
      stationId,
      evseId,
      ownedSessionTransactionId,
    },
  };
}

/** Fail-closed presentation of a Station GraphQL driver command decision. */
export function presentDriverCommandDecision(
  payload: DriverCommandDecisionPayload,
): DriverCommandPresentation {
  const interpreted = interpretDriverCommandDecision(payload);
  const mayObserveAsSimulator = interpreted.mayObserveAsSimulator === true;
  const headline = mayObserveAsSimulator
    ? "Sandbox SIMULATOR dispatch accepted (not physical LIVE)"
    : interpreted.disposition === "DENIED_LIVE_HARDWARE_DISABLED"
      ? "Live hardware dispatch DISABLED"
      : "Command denied";

  return {
    title: "Command result",
    liveActionsAllowed: false,
    liveRemoteStartStopGate: false,
    mayObserveAsLive: false,
    mayObserveAsSimulator,
    disposition: String(interpreted.disposition),
    dispatchMode: payload.dispatchMode,
    action: payload.action,
    stationId: payload.stationId ?? null,
    evseId: typeof payload.evseId === "number" ? payload.evseId : null,
    commandId: mayObserveAsSimulator ? payload.commandId ?? null : null,
    detail: payload.detail?.trim() || interpreted.messageKey,
    messageKey: interpreted.messageKey,
    statusTone: mayObserveAsSimulator ? "simulator" : "denied",
    headline,
  };
}

export function presentDriverCommandFailure(message: string): DriverCommandPresentation {
  return {
    title: "Command result",
    liveActionsAllowed: false,
    liveRemoteStartStopGate: false,
    mayObserveAsLive: false,
    mayObserveAsSimulator: false,
    disposition: "DENIED_LIVE_HARDWARE_DISABLED",
    dispatchMode: "DISABLED",
    action: "unknown",
    stationId: null,
    evseId: null,
    commandId: null,
    detail: message,
    messageKey: "charging.liveHardwareDisabled",
    statusTone: "blocked",
    headline: "Evaluate blocked",
  };
}
