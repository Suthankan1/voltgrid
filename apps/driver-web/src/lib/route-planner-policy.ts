/**
 * DRV-07 route planner policy.
 * Licensed routing provider stays disabled; never guarantee SoC or availability.
 */

export type LicensedRoutingProviderMode = "DISABLED";

export const LICENSED_ROUTING_PROVIDER_MODE: LicensedRoutingProviderMode = "DISABLED";

export function mayCallLiveRoutingProvider(): boolean {
  return LICENSED_ROUTING_PROVIDER_MODE !== "DISABLED";
}

export function mayClaimGuaranteedArrivalSoc(): boolean {
  return false;
}

export function mayClaimGuaranteedChargerAvailability(): boolean {
  return false;
}
