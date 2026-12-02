import { DriverFeatureGates } from "./driver-feature-gates";

/** Mirrors station-service LiveHardwareDispatchMode for the driver shell. */
export const LiveHardwareDispatchMode = {
  DISABLED: "DISABLED",
  SIMULATOR: "SIMULATOR",
} as const;

export type LiveHardwareDispatchMode =
  (typeof LiveHardwareDispatchMode)[keyof typeof LiveHardwareDispatchMode];

export type DriverCommandDisposition =
  | "DENIED_LIVE_HARDWARE_DISABLED"
  | "DENIED_INVALID_TARGET"
  | "DENIED_MISSING_OWNERSHIP"
  | "DENIED_MISSING_IDEMPOTENCY_KEY"
  | "DENIED_UNSUPPORTED_CAPABILITY"
  | "DENIED_STALE_OR_UNKNOWN_STATUS"
  | "DENIED_NOT_DEFINITIVELY_AVAILABLE"
  | "DENIED_FOREIGN_OR_MISSING_SESSION"
  | "ACCEPTED_FOR_DISPATCH";

/**
 * Client-side production policy: live remote start/stop stays DISABLED.
 * Does not invent charger commands or claim physical observation.
 */
export function currentLiveHardwareDispatchMode(): LiveHardwareDispatchMode {
  return LiveHardwareDispatchMode.DISABLED;
}

export function maySubmitLiveRemoteCommand(): boolean {
  return (
    DriverFeatureGates.liveRemoteStartStop &&
    currentLiveHardwareDispatchMode() !== LiveHardwareDispatchMode.DISABLED
  );
}

/** Sandbox observe-only: SIMULATOR ACCEPTED is not physical live enablement. */
export function mayObserveAsSimulatorSuccess(payload: DriverCommandDecisionPayload): boolean {
  return (
    payload.dispatchMode === LiveHardwareDispatchMode.SIMULATOR &&
    payload.disposition === "ACCEPTED_FOR_DISPATCH" &&
    payload.dispatched === true &&
    !!payload.commandId
  );
}

export function mapDeniedDispositionMessageKey(disposition: DriverCommandDisposition): string {
  switch (disposition) {
    case "DENIED_LIVE_HARDWARE_DISABLED":
      return "charging.liveHardwareDisabled";
    case "DENIED_INVALID_TARGET":
      return "charging.invalidTarget";
    case "DENIED_MISSING_OWNERSHIP":
      return "charging.ownershipRequired";
    case "DENIED_MISSING_IDEMPOTENCY_KEY":
      return "charging.idempotencyRequired";
    case "DENIED_UNSUPPORTED_CAPABILITY":
      return "charging.startDenied";
    case "DENIED_STALE_OR_UNKNOWN_STATUS":
      return "charging.statusNotFresh";
    case "DENIED_NOT_DEFINITIVELY_AVAILABLE":
      return "charging.notAvailable";
    case "DENIED_FOREIGN_OR_MISSING_SESSION":
      return "charging.foreignSession";
    case "ACCEPTED_FOR_DISPATCH":
      return "charging.acceptedForDispatch";
    default:
      return "charging.commandDenied";
  }
}

/** GraphQL DriverCommandDecision payload from Station (DRV-04 product surface). */
export type DriverCommandDecisionPayload = {
  disposition: string;
  dispatchMode: string;
  action: string;
  stationId?: string | null;
  evseId?: number | null;
  idempotencyKey?: string | null;
  commandId?: string | null;
  detail?: string | null;
  dispatched: boolean;
};

/**
 * Fail-closed interpretation of Station GraphQL driver command decisions.
 * Never treats non-DISABLED dispatchMode or dispatched=true as live-enabled while gates are off.
 * SIMULATOR ACCEPTED may be observed as sandbox success only (mayObserveAsLive stays false).
 */
export function interpretDriverCommandDecision(
  payload: DriverCommandDecisionPayload,
): {
  mayObserveAsLive: boolean;
  mayObserveAsSimulator: boolean;
  messageKey: string;
  disposition: DriverCommandDisposition | string;
} {
  const disposition = payload.disposition as DriverCommandDisposition;

  if (mayObserveAsSimulatorSuccess(payload)) {
    return {
      mayObserveAsLive: false,
      mayObserveAsSimulator: true,
      messageKey: "charging.acceptedForDispatch",
      disposition: "ACCEPTED_FOR_DISPATCH",
    };
  }

  if (
    payload.dispatched === true ||
    payload.dispatchMode !== LiveHardwareDispatchMode.DISABLED ||
    disposition === "ACCEPTED_FOR_DISPATCH"
  ) {
    // Product live gates remain off: never surface a LIVE success claim from a suspicious payload.
    if (!maySubmitLiveRemoteCommand()) {
      return {
        mayObserveAsLive: false,
        mayObserveAsSimulator: false,
        messageKey: "charging.liveHardwareDisabled",
        disposition: "DENIED_LIVE_HARDWARE_DISABLED",
      };
    }
  }
  return {
    mayObserveAsLive: false,
    mayObserveAsSimulator: false,
    messageKey: mapDeniedDispositionMessageKey(disposition),
    disposition,
  };
}
