/**
 * DRV-09 waitlist policy.
 * Distinct from reservations; start time is never guaranteed.
 */

export type GuaranteedStartTimeMode = "DISABLED";

export const GUARANTEED_START_TIME_MODE: GuaranteedStartTimeMode = "DISABLED";
export const MIN_ETA_SAMPLES = 5;

export function mayClaimGuaranteedStartTime(): boolean {
  return GUARANTEED_START_TIME_MODE !== "DISABLED";
}

export function etaIsUncertain(sampleSize: number): boolean {
  return sampleSize < MIN_ETA_SAMPLES;
}
