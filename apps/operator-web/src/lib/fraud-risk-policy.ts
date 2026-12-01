/**
 * ADM-04 fraud/risk policy.
 * Automatic adverse decisions stay disabled; flags require manual review.
 */

export type AdverseActionMode = "DISABLED";

export const ADVERSE_ACTION_MODE: AdverseActionMode = "DISABLED";

export function mayApplyAutomaticAdverseAction(): boolean {
  return ADVERSE_ACTION_MODE !== "DISABLED";
}

export function shouldFlagAsDuplicate(input: {
  idempotentRetry: boolean;
  distinctOperation: boolean;
}): boolean {
  if (input.idempotentRetry) return false;
  return input.distinctOperation;
}

export function redactEvidence(evidence: Record<string, string>): Record<string, string> {
  const sensitive = new Set(["token", "password", "cardNumber", "cvv", "authorizationToken", "pan", "email", "phone"]);
  const out: Record<string, string> = {};
  for (const [key, value] of Object.entries(evidence)) {
    out[key] = sensitive.has(key) || key.toLowerCase().includes("token") ? "[REDACTED]" : value;
  }
  return out;
}
