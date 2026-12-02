/**
 * OPS-04 SLA analytics policy.
 * Public uptime claims stay disabled; zero denominator is never 100%.
 */

export type PublicUptimeClaimMode = "DISABLED";

export const PUBLIC_UPTIME_CLAIM_MODE: PublicUptimeClaimMode = "DISABLED";

export function mayPublishPublicUptimeClaim(input: {
  insufficientData: boolean;
  denominator: number;
}): boolean {
  if (PUBLIC_UPTIME_CLAIM_MODE === "DISABLED") return false;
  return !input.insufficientData && input.denominator > 0;
}

export function ratioOrNull(numerator: number, denominator: number): number | null {
  if (denominator <= 0) return null;
  return Math.round((numerator * 10000) / denominator);
}

export type SlaAnalyticsStatusLike = {
  publicUptimeClaimMode: string;
  publicUptimeClaimAllowed: boolean;
  zeroDenominatorCountsAsPerfect: boolean;
};

export type SlaAnalyticsGateInterpretation = {
  publicUptimeClaimAllowed: boolean;
  zeroDenominatorCountsAsPerfect: boolean;
  claimModeLabel: string;
  detail: string;
};

/**
 * Fail-closed public uptime claim interpretation for operator UI.
 */
export function interpretSlaAnalyticsStatus(
  status: SlaAnalyticsStatusLike | null | undefined,
): SlaAnalyticsGateInterpretation {
  if (!status) {
    return {
      publicUptimeClaimAllowed: false,
      zeroDenominatorCountsAsPerfect: false,
      claimModeLabel: "DISABLED",
      detail:
        "SLA analytics gates could not be verified — public uptime claims stay DISABLED; zero denominator never counts as perfect.",
    };
  }

  const reported = status.publicUptimeClaimMode.trim().toUpperCase();
  const honestDisabled = reported === "DISABLED";
  if (
    !honestDisabled ||
    status.publicUptimeClaimAllowed ||
    status.zeroDenominatorCountsAsPerfect
  ) {
    return {
      publicUptimeClaimAllowed: false,
      zeroDenominatorCountsAsPerfect: false,
      claimModeLabel: "DISABLED",
      detail:
        "PublicUptimeClaimMode stays DISABLED — public uptime claims and zero-denominator perfection remain withheld regardless of GraphQL claims.",
    };
  }

  return {
    publicUptimeClaimAllowed: false,
    zeroDenominatorCountsAsPerfect: false,
    claimModeLabel: "DISABLED",
    detail:
      "PublicUptimeClaimMode is DISABLED. Internal metric snapshots may list; Trust Layer public uptime claims stay withheld.",
  };
}
