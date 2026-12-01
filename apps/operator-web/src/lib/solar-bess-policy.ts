/**
 * ENR-03 solar / BESS policy.
 * Live inverter/partner dispatch stays disabled; safe fallback on bad telemetry.
 */

export type SolarBessDispatchMode = "DISABLED";

export const SOLAR_BESS_DISPATCH_MODE: SolarBessDispatchMode = "DISABLED";

export function mayDispatchLiveSolarBessSetpoint(): boolean {
  return SOLAR_BESS_DISPATCH_MODE !== "DISABLED";
}

export function mayAuthorizePartnerIntegration(): boolean {
  return false;
}

export function shouldUseSafeFallback(args: {
  meterFresh: boolean;
  pvFresh: boolean;
  batteryFresh: boolean;
  siteOutage: boolean;
}): boolean {
  return args.siteOutage || !args.meterFresh || !args.pvFresh || !args.batteryFresh;
}

export function respectsBatterySocBounds(
  targetBatteryPowerWatts: number,
  socPercent: number,
  minSocPercent: number,
  maxSocPercent: number
): boolean {
  if (targetBatteryPowerWatts > 0 && socPercent >= maxSocPercent) return false;
  if (targetBatteryPowerWatts < 0 && socPercent <= minSocPercent) return false;
  return true;
}
