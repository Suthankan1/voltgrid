/**
 * ENR-03 solar / BESS policy.
 * Live inverter/partner dispatch stays disabled; safe fallback on bad telemetry.
 */

export type SolarBessDispatchMode = "DISABLED";

export const SOLAR_BESS_DISPATCH_MODE: SolarBessDispatchMode = "DISABLED";

export function mayDispatchLiveSolarBessSetpoint(): boolean {
  return false;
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

export type SolarBessStatusLike = {
  dispatchMode: string;
  liveInverterDispatchAllowed: boolean;
  shadowPlanningAllowed: boolean;
  safeFallbackPreferredOnStaleTelemetry: boolean;
};

export type SolarBessGateInterpretation = {
  dispatchMode: SolarBessDispatchMode;
  liveInverterDispatchAllowed: boolean;
  shadowPlanningAllowed: boolean;
  safeFallbackPreferredOnStaleTelemetry: boolean;
  detail: string;
};

/**
 * Fail-closed ENR-03 gate interpretation for operator UI.
 * GraphQL ENABLED / dispatch-true echoes still render as DISABLED.
 */
export function interpretSolarBessStatus(
  status: SolarBessStatusLike | null | undefined,
): SolarBessGateInterpretation {
  if (!status) {
    return {
      dispatchMode: SOLAR_BESS_DISPATCH_MODE,
      liveInverterDispatchAllowed: false,
      shadowPlanningAllowed: false,
      safeFallbackPreferredOnStaleTelemetry: true,
      detail:
        "Solar/BESS gates could not be verified — live inverter dispatch stays DISABLED; prefer safe fallback.",
    };
  }

  const reported = status.dispatchMode.trim().toUpperCase();
  const suspicious =
    reported !== "DISABLED" || status.liveInverterDispatchAllowed === true;

  return {
    dispatchMode: SOLAR_BESS_DISPATCH_MODE,
    liveInverterDispatchAllowed: false,
    shadowPlanningAllowed: status.shadowPlanningAllowed === true,
    safeFallbackPreferredOnStaleTelemetry:
      status.safeFallbackPreferredOnStaleTelemetry !== false,
    detail: suspicious
      ? "SolarBessDispatchMode stays DISABLED — live inverter/partner dispatch remains withheld regardless of GraphQL echoes."
      : "SolarBessDispatchMode is DISABLED. Shadow planning may proceed; live inverter dispatch stays withheld.",
  };
}
