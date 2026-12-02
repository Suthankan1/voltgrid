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


export type FraudRiskStatusLike = {
  adverseActionMode: string;
  adverseActionAllowed: boolean;
  manualReviewRequired: boolean;
};

export type FraudRiskGateInterpretation = {
  adverseActionAllowed: boolean;
  manualReviewRequired: boolean;
  adverseModeLabel: string;
  detail: string;
};

/**
 * Fail-closed ADM-04 adverse-action interpretation for operator UI.
 * GraphQL ENABLED claims still render as DISABLED.
 */
export function interpretFraudRiskStatus(
  status: FraudRiskStatusLike | null | undefined,
): FraudRiskGateInterpretation {
  if (!status) {
    return {
      adverseActionAllowed: false,
      manualReviewRequired: true,
      adverseModeLabel: "DISABLED",
      detail:
        "Fraud risk gates could not be verified — automatic adverse actions stay DISABLED; manual review remains required.",
    };
  }

  const reported = status.adverseActionMode.trim().toUpperCase();
  const honestDisabled = reported === "DISABLED";
  if (!honestDisabled || status.adverseActionAllowed) {
    return {
      adverseActionAllowed: false,
      manualReviewRequired: true,
      adverseModeLabel: "DISABLED",
      detail:
        "AdverseActionMode stays DISABLED — automatic adverse actions remain withheld regardless of GraphQL claims; flags queue for manual review only.",
    };
  }

  return {
    adverseActionAllowed: false,
    manualReviewRequired: true,
    adverseModeLabel: "DISABLED",
    detail:
      "AdverseActionMode is DISABLED. Queued flags require human review; automatic account/session adverse actions stay withheld.",
  };
}
