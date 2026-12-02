import { DriverFeatureGates } from "./driver-feature-gates";

/**
 * Fail-closed presentation policy for DRV-01 `driverShellStatus` (Station GraphQL).
 * Never enables live remote start/stop, licensed payments/maps, offline financial
 * cache, charger-local offline auth, or universal offline start in the driver shell.
 */

export type DriverShellStatusPayload = {
  liveRemoteStartStop: boolean;
  licensedPaymentCapture: boolean;
  licensedMapTiles: boolean;
  offlineSensitiveFinancialCache: boolean;
  nativeTranslationReviewComplete: boolean;
  chargerOfflineAuthorization: boolean;
  universalOfflineStart: boolean;
  shellRoutesDocumented: boolean;
};

export type DriverShellStatusSnapshot =
  | { state: "live"; status: DriverShellStatusPayload; detail: string }
  | { state: "unavailable"; status: DriverShellStatusPayload; detail: string }
  | { state: "missing"; status: DriverShellStatusPayload; detail: string };

export const DISABLED_DRIVER_SHELL_STATUS: DriverShellStatusPayload = {
  liveRemoteStartStop: false,
  licensedPaymentCapture: false,
  licensedMapTiles: false,
  offlineSensitiveFinancialCache: false,
  nativeTranslationReviewComplete: false,
  chargerOfflineAuthorization: false,
  universalOfflineStart: false,
  shellRoutesDocumented: true,
};

function isBoolean(value: unknown): value is boolean {
  return typeof value === "boolean";
}

export function validDriverShellStatus(value: unknown): value is DriverShellStatusPayload {
  if (!value || typeof value !== "object") return false;
  const row = value as Record<string, unknown>;
  return (
    isBoolean(row.liveRemoteStartStop) &&
    isBoolean(row.licensedPaymentCapture) &&
    isBoolean(row.licensedMapTiles) &&
    isBoolean(row.offlineSensitiveFinancialCache) &&
    isBoolean(row.nativeTranslationReviewComplete) &&
    isBoolean(row.chargerOfflineAuthorization) &&
    isBoolean(row.universalOfflineStart) &&
    isBoolean(row.shellRoutesDocumented)
  );
}

function anyCapabilityEnabled(payload: DriverShellStatusPayload): boolean {
  return (
    payload.liveRemoteStartStop ||
    payload.licensedPaymentCapture ||
    payload.licensedMapTiles ||
    payload.offlineSensitiveFinancialCache ||
    payload.nativeTranslationReviewComplete ||
    payload.chargerOfflineAuthorization ||
    payload.universalOfflineStart
  );
}

/**
 * Interprets a Station `driverShellStatus` row. Suspicious enablement claims are
 * refused; local product gates stay authoritative and DISABLED.
 */
export function interpretDriverShellStatus(
  payload: DriverShellStatusPayload | null | undefined,
): {
  status: DriverShellStatusPayload;
  shellRoutesDocumented: boolean;
  liveCapabilitiesEnabled: boolean;
  detail: string;
} {
  if (!payload) {
    return {
      status: { ...DISABLED_DRIVER_SHELL_STATUS },
      shellRoutesDocumented: DISABLED_DRIVER_SHELL_STATUS.shellRoutesDocumented,
      liveCapabilitiesEnabled: false,
      detail: "driverShellStatus missing — live capabilities withheld",
    };
  }

  const localGateLeak =
    DriverFeatureGates.liveRemoteStartStop ||
    DriverFeatureGates.licensedPaymentCapture ||
    DriverFeatureGates.licensedMapTiles ||
    DriverFeatureGates.offlineSensitiveFinancialCache ||
    DriverFeatureGates.nativeTranslationReviewComplete ||
    DriverFeatureGates.chargerOfflineAuthorization ||
    DriverFeatureGates.universalOfflineStart;

  const suspicious = anyCapabilityEnabled(payload) || localGateLeak;

  return {
    status: {
      ...DISABLED_DRIVER_SHELL_STATUS,
      shellRoutesDocumented: payload.shellRoutesDocumented === true,
    },
    shellRoutesDocumented: payload.shellRoutesDocumented === true,
    liveCapabilitiesEnabled: false,
    detail: suspicious
      ? "refusing live/licensed enablement claims while product gates stay DISABLED"
      : "shell routes documented; live remote/payment/map/offline-auth capabilities DISABLED",
  };
}

export function mayCacheSensitiveFinancialFromShell(
  payload: DriverShellStatusPayload | null | undefined,
): boolean {
  const interpreted = interpretDriverShellStatus(payload);
  return (
    interpreted.status.offlineSensitiveFinancialCache &&
    DriverFeatureGates.offlineSensitiveFinancialCache
  );
}
