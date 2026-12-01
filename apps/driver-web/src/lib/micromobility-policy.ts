/**
 * MIC-01 micromobility policy.
 * Battery swap stays disabled; no passenger-car assumptions.
 */

export type BatterySwapMode = "DISABLED";
export type MicromobilityVehicleClass = "TWO_WHEELER" | "THREE_WHEELER";

export const BATTERY_SWAP_MODE: BatterySwapMode = "DISABLED";

export function mayActivateBatterySwap(): boolean {
  return BATTERY_SWAP_MODE !== "DISABLED";
}

export function isMicromobilityClass(value: string): value is MicromobilityVehicleClass {
  return value === "TWO_WHEELER" || value === "THREE_WHEELER";
}
