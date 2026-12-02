/**
 * MIC-01 micromobility policy (operator).
 * Battery swap stays disabled; no passenger-car assumptions.
 */

export type BatterySwapMode = "DISABLED";
export type MicromobilityVehicleClass = "TWO_WHEELER" | "THREE_WHEELER";

export const BATTERY_SWAP_MODE: BatterySwapMode = "DISABLED";

export function mayActivateBatterySwap(): boolean {
  return false;
}

export function isMicromobilityClass(value: string): value is MicromobilityVehicleClass {
  return value === "TWO_WHEELER" || value === "THREE_WHEELER";
}

export type MicromobilityStatusLike = {
  batterySwapMode: string;
  batterySwapAllowed: boolean;
  profileRegistrationAllowed: boolean;
};

export type MicromobilityGateInterpretation = {
  batterySwapMode: BatterySwapMode;
  batterySwapAllowed: boolean;
  batterySwapClaimed: boolean;
  profileRegistrationAllowed: boolean;
  detail: string;
};

/**
 * Fail-closed MIC-01 battery-swap gates for operator UI.
 * GraphQL batterySwapAllowed / ENABLED echoes still render as DISABLED / false.
 */
export function interpretMicromobilityStatus(
  status: MicromobilityStatusLike | null | undefined,
): MicromobilityGateInterpretation {
  if (!status) {
    return {
      batterySwapMode: BATTERY_SWAP_MODE,
      batterySwapAllowed: false,
      batterySwapClaimed: false,
      profileRegistrationAllowed: false,
      detail:
        "Micromobility gates could not be verified — BatterySwapMode stays DISABLED; battery swap is never activated.",
    };
  }

  const reported = status.batterySwapMode.trim().toUpperCase();
  const suspicious = reported !== "DISABLED" || status.batterySwapAllowed === true;

  return {
    batterySwapMode: BATTERY_SWAP_MODE,
    batterySwapAllowed: false,
    batterySwapClaimed: false,
    profileRegistrationAllowed: status.profileRegistrationAllowed === true,
    detail: suspicious
      ? "BatterySwapMode stays DISABLED — battery swap remains withheld regardless of GraphQL echoes."
      : "BatterySwapMode is DISABLED. Profile registration may proceed; battery swap stays withheld. No passenger-car assumptions.",
  };
}
