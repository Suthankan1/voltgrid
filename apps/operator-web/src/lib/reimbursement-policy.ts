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
