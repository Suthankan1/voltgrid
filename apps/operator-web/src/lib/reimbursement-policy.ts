/**
 * FLT-03 reimbursement policy.
 * Accounting export is allowed; automatic payout stays disabled.
 */

export type ReimbursementPayoutMode = "DISABLED";

export const REIMBURSEMENT_PAYOUT_MODE: ReimbursementPayoutMode = "DISABLED";

export function mayAutoPayoutReimbursement(): boolean {
  return REIMBURSEMENT_PAYOUT_MODE !== "DISABLED";
}

export function mayExportApprovedClaim(status: string): boolean {
  return status === "APPROVED" || status === "ADJUSTED";
}

export type ReimbursementStatusLike = {
  payoutMode: string;
  payoutEnabled: boolean;
  accountingExportAllowed: boolean;
};

export type ReimbursementGateInterpretation = {
  payoutMode: ReimbursementPayoutMode;
  payoutEnabled: boolean;
  accountingExportAllowed: boolean;
  detail: string;
};

/**
 * Fail-closed FLT-03 payout gates for operator UI.
 * GraphQL ENABLED payout claims still render as DISABLED.
 */
export function interpretReimbursementStatus(
  status: ReimbursementStatusLike | null | undefined,
): ReimbursementGateInterpretation {
  if (!status) {
    return {
      payoutMode: REIMBURSEMENT_PAYOUT_MODE,
      payoutEnabled: false,
      accountingExportAllowed: true,
      detail:
        "Reimbursement gates could not be verified — automatic bank/payroll payout stays DISABLED; accounting export remains the only settlement path.",
    };
  }

  const reported = status.payoutMode.trim().toUpperCase();
  const suspicious = reported !== "DISABLED" || status.payoutEnabled === true;
  return {
    payoutMode: REIMBURSEMENT_PAYOUT_MODE,
    payoutEnabled: false,
    accountingExportAllowed: status.accountingExportAllowed !== false,
    detail: suspicious
      ? "ReimbursementPayoutMode stays DISABLED — bank/payroll payout claims remain withheld regardless of GraphQL echoes. Accounting export only."
      : "ReimbursementPayoutMode is DISABLED. Accounting export is allowed; no bank/payroll payout path.",
  };
}
