/**
 * FLT-02 corporate allowance policy.
 * Provider settlement/payout stays disabled; local reserve/consume/release only.
 */

export type AllowanceSettlementMode = "DISABLED";

export const ALLOWANCE_SETTLEMENT_MODE: AllowanceSettlementMode = "DISABLED";

export function maySettleAllowanceWithProvider(): boolean {
  return ALLOWANCE_SETTLEMENT_MODE !== "DISABLED";
}

export function mayOverrideBudgetWithoutAudit(): boolean {
  return false;
}

export function availableMinor(input: {
  budgetMinor: number;
  reservedOutstandingMinor: number;
  consumedNetMinor: number;
}): number {
  return Math.max(
    0,
    input.budgetMinor - input.reservedOutstandingMinor - input.consumedNetMinor
  );
}
