/**
 * CORE-04 connector status freshness policy.
 * STALE/UNKNOWN never count as free capacity; CommercialActivationGate stays unwired.
 */

import type { ConnectorStatus, StatusFreshness } from "./station-api";

export type StatusFreshnessPolicyLike = {
  staleAfterSeconds: number;
  maxFutureSkewSeconds: number;
  commercialActivationWired: boolean;
  staleCountsAsAvailable: boolean;
};

export type StatusFreshnessGateInterpretation = {
  staleAfterSeconds: number;
  maxFutureSkewSeconds: number;
  commercialActivationWired: boolean;
  staleCountsAsAvailable: boolean;
  detail: string;
};

export const DISABLED_STATUS_FRESHNESS_POLICY: StatusFreshnessPolicyLike = {
  staleAfterSeconds: 0,
  maxFutureSkewSeconds: 0,
  commercialActivationWired: false,
  staleCountsAsAvailable: false,
};

/**
 * Fail-closed CORE-04 policy gates for operator UI.
 * GraphQL true echoes for staleCountsAsAvailable / commercialActivationWired
 * still render as false.
 */
export function interpretStatusFreshnessPolicy(
  policy: StatusFreshnessPolicyLike | null | undefined,
): StatusFreshnessGateInterpretation {
  if (!policy) {
    return {
      ...DISABLED_STATUS_FRESHNESS_POLICY,
      detail:
        "Connector freshness policy could not be verified — STALE/UNKNOWN never count as available; CommercialActivationGate stays unwired.",
    };
  }

  const staleAfterSeconds =
    Number.isFinite(policy.staleAfterSeconds) && policy.staleAfterSeconds > 0
      ? Math.trunc(policy.staleAfterSeconds)
      : 0;
  const maxFutureSkewSeconds =
    Number.isFinite(policy.maxFutureSkewSeconds) && policy.maxFutureSkewSeconds >= 0
      ? Math.trunc(policy.maxFutureSkewSeconds)
      : 0;

  const suspicious =
    policy.staleCountsAsAvailable === true ||
    policy.commercialActivationWired === true;

  return {
    staleAfterSeconds,
    maxFutureSkewSeconds,
    commercialActivationWired: false,
    staleCountsAsAvailable: false,
    detail: suspicious
      ? "Freshness gates stay fail-closed — STALE/UNKNOWN never count as available and CommercialActivationGate stays unwired regardless of GraphQL echoes."
      : `Freshness thresholds: stale after ${staleAfterSeconds}s; max future skew ${maxFutureSkewSeconds}s. STALE/UNKNOWN never count as available; CommercialActivationGate stays unwired.`,
  };
}

export function normalizeStatusFreshness(
  value: string | null | undefined,
): StatusFreshness {
  if (value === "FRESH" || value === "STALE" || value === "UNKNOWN") {
    return value;
  }
  return "UNKNOWN";
}

/**
 * Honest definitive availability for operator chrome.
 * Only AVAILABLE + FRESH may be treated as free capacity; GraphQL true echoes
 * for stale/unknown connectors still render false.
 */
export function isHonestlyDefinitivelyAvailable(connector: {
  status: ConnectorStatus;
  statusFreshness?: string | null;
  definitivelyAvailable?: boolean | null;
}): boolean {
  const freshness = normalizeStatusFreshness(connector.statusFreshness);
  // STALE/UNKNOWN never count as free capacity — ignore GraphQL true echoes.
  if (connector.status !== "AVAILABLE" || freshness !== "FRESH") {
    return false;
  }
  return true;
}

export function freshnessTrustLabel(freshness: StatusFreshness): string {
  switch (freshness) {
    case "FRESH":
      return "Fresh observation";
    case "STALE":
      return "Stale — not free capacity";
    case "UNKNOWN":
      return "Unknown freshness — not free capacity";
  }
}
