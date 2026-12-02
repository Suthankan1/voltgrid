/**
 * Fail-closed presentation policy for OPS-01 remoteCommandCapabilityStatus.
 * Never enables extended commands or CommercialActivationGate in the operator UI.
 */

export type RemoteCommandCapabilityStatusPayload = {
  startStopCapabilityGated: boolean;
  unlockEnabled: boolean;
  resetEnabled: boolean;
  changeAvailabilityEnabled: boolean;
  firmwareUpdateEnabled: boolean;
  commercialActivationWired: boolean;
};

export type RemoteCommandCapabilityStatusSnapshot =
  | { state: "live"; status: RemoteCommandCapabilityStatusPayload }
  | { state: "unavailable"; status: RemoteCommandCapabilityStatusPayload; message: string }
  | { state: "missing"; status: RemoteCommandCapabilityStatusPayload; message: string };

export const DISABLED_REMOTE_COMMAND_CAPABILITY_STATUS: RemoteCommandCapabilityStatusPayload =
  {
    startStopCapabilityGated: true,
    unlockEnabled: false,
    resetEnabled: false,
    changeAvailabilityEnabled: false,
    firmwareUpdateEnabled: false,
    commercialActivationWired: false,
  };

function isBoolean(value: unknown): value is boolean {
  return typeof value === "boolean";
}

export function validRemoteCommandCapabilityStatus(
  value: unknown,
): value is RemoteCommandCapabilityStatusPayload {
  if (!value || typeof value !== "object") return false;
  const row = value as Record<string, unknown>;
  return (
    isBoolean(row.startStopCapabilityGated) &&
    isBoolean(row.unlockEnabled) &&
    isBoolean(row.resetEnabled) &&
    isBoolean(row.changeAvailabilityEnabled) &&
    isBoolean(row.firmwareUpdateEnabled) &&
    isBoolean(row.commercialActivationWired)
  );
}

export function interpretRemoteCommandCapabilityStatus(
  payload: RemoteCommandCapabilityStatusPayload | null | undefined,
): {
  status: RemoteCommandCapabilityStatusPayload;
  extendedCommandsEnabled: boolean;
  commercialActivationWired: boolean;
  detail: string;
} {
  if (!payload) {
    return {
      status: DISABLED_REMOTE_COMMAND_CAPABILITY_STATUS,
      extendedCommandsEnabled: false,
      commercialActivationWired: false,
      detail: "capability status missing — extended commands withheld",
    };
  }

  const suspiciousExtended =
    payload.unlockEnabled ||
    payload.resetEnabled ||
    payload.changeAvailabilityEnabled ||
    payload.firmwareUpdateEnabled ||
    payload.commercialActivationWired;

  return {
    status: { ...DISABLED_REMOTE_COMMAND_CAPABILITY_STATUS },
    extendedCommandsEnabled: false,
    commercialActivationWired: false,
    detail: suspiciousExtended
      ? "refusing extended/commercial enablement claims while product gates stay DISABLED"
      : "start/stop capability-gated; extended commands DISABLED; CommercialActivationGate unwired",
  };
}
