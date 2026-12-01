import { DriverFeatureGates } from "./driver-feature-gates";
import { maySubmitLiveRemoteCommand } from "./driver-command-policy";
import {
  mayCacheOffline,
  offlineAvailabilityClaimAllowed,
  type OfflineCacheClass,
} from "./offline-shell-policy";

/**
 * OPS-05 / DRV connectivity policy.
 * PWA shell offline caching is separate from charger offline capability.
 */
export const ChargerOfflineCapabilityMode = {
  DISABLED: "DISABLED",
} as const;

export function currentChargerOfflineCapabilityMode(): string {
  return ChargerOfflineCapabilityMode.DISABLED;
}

export function mayAttemptOfflineStart(): boolean {
  return (
    DriverFeatureGates.universalOfflineStart &&
    DriverFeatureGates.chargerOfflineAuthorization &&
    currentChargerOfflineCapabilityMode() !== ChargerOfflineCapabilityMode.DISABLED
  );
}

export function maySubmitLiveRemoteCommandWhileDisconnected(input: {
  appOnline: boolean;
  stationReachable: boolean;
}): boolean {
  if (!input.appOnline || !input.stationReachable) {
    return false;
  }
  if (mayAttemptOfflineStart()) {
    return false; // offline start is not a substitute for live remote dispatch
  }
  return maySubmitLiveRemoteCommand();
}

export function shellMayCache(cacheClass: OfflineCacheClass): boolean {
  return mayCacheOffline(cacheClass);
}

export function shellMayClaimAvailabilityOffline(): boolean {
  return offlineAvailabilityClaimAllowed();
}
