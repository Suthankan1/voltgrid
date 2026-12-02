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

/**
 * DRV-05 / VG-208: OCPP Accepted (or command ACCEPTED) is not a charging claim.
 * Live session UI must not treat Accepted as in-progress charging or payment success.
 */
export function acceptedCommandImpliesCharging(): boolean {
  return false;
}

/**
 * Observed / FRESH measurement labels are observation-only — never payment success
 * or settled charging completion while payment display stays DISABLED.
 */
export function observedMeasurementImpliesChargingOrPayment(
  freshness: MeasurementFreshness = "FRESH",
): boolean {
  const label = offlineSessionStatusLabel(freshness);
  if (label === "session.status.observed") {
    return mayShowPaymentSuccess();
  }
  return false;
}

export type LiveSessionDecisionLike = {
  transportMode?: string | null;
  paymentDisplayMode?: string | null;
  measurementFreshness?: MeasurementFreshness | string | null;
  deliveredEnergyStatus?: string | null;
  estimateStatus?: string | null;
};

/**
 * Fail-closed interpreter for DRV-05 GraphQL snapshots.
 * Suspicious ENABLED/STREAMING/SETTLED modes never unlock live payment UI while product gates stay off.
 */
export function interpretLiveSessionSnapshot(snapshot: LiveSessionDecisionLike | null | undefined): {
  mayPoll: boolean;
  mayShowPaymentSuccess: boolean;
  mayClaimDefinitiveMeasurement: boolean;
  mayShowSettledCost: boolean;
  detail: string;
} {
  if (!snapshot) {
    return {
      mayPoll: false,
      mayShowPaymentSuccess: false,
      mayClaimDefinitiveMeasurement: false,
      mayShowSettledCost: false,
      detail: "live session snapshot missing",
    };
  }

  const transport = (snapshot.transportMode ?? "").toUpperCase();
  const payment = (snapshot.paymentDisplayMode ?? "").toUpperCase();
  const freshness = (snapshot.measurementFreshness ?? "UNKNOWN") as MeasurementFreshness;
  const energy = (snapshot.deliveredEnergyStatus ?? "").toUpperCase();
  const estimate = (snapshot.estimateStatus ?? "").toUpperCase();

  const suspiciousLive =
    transport.includes("STREAM") ||
    transport.includes("ENABLED") ||
    payment.includes("ENABLED") ||
    payment.includes("LIVE") ||
    estimate.includes("SETTLED");

  // Product gates keep payment/settlement closed; only honest POLL_ONLY may continue polling.
  return {
    mayPoll: transport === LiveSessionTransportMode.POLL_ONLY && !suspiciousLive,
    mayShowPaymentSuccess: false,
    mayClaimDefinitiveMeasurement:
      !suspiciousLive && energy === "KNOWN" && mayClaimDefinitiveMeasurement(freshness),
    mayShowSettledCost: false,
    detail: suspiciousLive
      ? "refusing suspicious live/payment modes while gates stay DISABLED"
      : "payment display DISABLED; poll-only projection",
  };
}
