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
