import { DriverFeatureGates } from "./driver-feature-gates";

export const LiveSessionTransportMode = {
  POLL_ONLY: "POLL_ONLY",
} as const;

export const LiveSessionPaymentDisplayMode = {
  DISABLED: "DISABLED",
} as const;

export type MeasurementFreshness = "FRESH" | "STALE" | "UNKNOWN";

export const LIVE_SESSION_POLL_BACKOFF_MS = [1_000, 2_000, 5_000, 10_000] as const;

export function currentTransportMode(): string {
  return LiveSessionTransportMode.POLL_ONLY;
}

export function mayShowPaymentSuccess(): boolean {
  return (
    DriverFeatureGates.licensedPaymentCapture &&
    LiveSessionPaymentDisplayMode.DISABLED !== "DISABLED"
  );
}

export function mayClaimDefinitiveMeasurement(freshness: MeasurementFreshness): boolean {
  return freshness === "FRESH";
}

/** Offline shell may cache session-status labels but must not claim definitive live values when stale/unknown. */
export function offlineSessionStatusLabel(freshness: MeasurementFreshness): string {
  if (freshness === "FRESH") {
    return "session.status.observed";
  }
  if (freshness === "STALE") {
    return "session.status.stale";
  }
  return "session.status.unknown";
}
