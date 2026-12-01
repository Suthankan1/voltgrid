import { DriverFeatureGates } from "./driver-feature-gates";

/** Mirrors station-service LiveHardwareDispatchMode for the driver shell. */
export const LiveHardwareDispatchMode = {
  DISABLED: "DISABLED",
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
 * Client-side policy: live remote start/stop stays off until product gates flip.
 * Does not invent charger commands or claim observation.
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
