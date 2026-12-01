import { DriverFeatureGates } from "./driver-feature-gates";

export type OfflineCacheClass = "shell-static" | "discovery-metadata" | "session-status" | "financial";

/**
 * Offline shell policy: shell UI may cache; sensitive financial data must not.
 * Freshness for session/status must remain truthful (never invent availability).
 */
export function mayCacheOffline(cacheClass: OfflineCacheClass): boolean {
  if (cacheClass === "financial") {
    return DriverFeatureGates.offlineSensitiveFinancialCache;
  }
  if (cacheClass === "shell-static" || cacheClass === "discovery-metadata") {
    return true;
  }
  // session-status: allow short-lived display cache only when not claiming definitive availability offline
  return cacheClass === "session-status";
}

export function offlineAvailabilityClaimAllowed(): boolean {
  // Offline shell must not claim definitive charger availability.
  return false;
}
