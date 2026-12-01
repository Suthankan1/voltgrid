/**
 * ENR-02 smart charging policy.
 * Live dispatch stays disabled; readiness is never guaranteed.
 */

export type SmartChargingDispatchMode = "DISABLED";

export const SMART_CHARGING_DISPATCH_MODE: SmartChargingDispatchMode = "DISABLED";

export function mayDispatchLiveSmartChargingProfile(): boolean {
  return SMART_CHARGING_DISPATCH_MODE !== "DISABLED";
}

export function mayClaimReadinessGuarantee(): boolean {
  return false;
}

export function ampsWithinSiteLimit(plannedAmps: number, siteLimitAmps: number): boolean {
  return plannedAmps > 0 && plannedAmps <= siteLimitAmps;
}
