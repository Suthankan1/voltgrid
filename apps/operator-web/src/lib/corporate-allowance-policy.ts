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
    input.budgetMinor - input.reservedOutstandingMinor - input.consumedNetMinor,
  );
}

export type CorporateAllowanceStatusLike = {
  settlementMode: string;
  settlementEnabled: boolean;
};

export type CorporateAllowanceGateInterpretation = {
  settlementMode: AllowanceSettlementMode;
  settlementEnabled: boolean;
  detail: string;
};

/**
 * Fail-closed FLT-02 settlement gates for operator UI.
 * GraphQL ENABLED settlement claims still render as DISABLED.
 */
export function interpretCorporateAllowanceStatus(
  status: CorporateAllowanceStatusLike | null | undefined,
): CorporateAllowanceGateInterpretation {
  if (!status) {
    return {
      settlementMode: ALLOWANCE_SETTLEMENT_MODE,
      settlementEnabled: false,
      detail:
        "Corporate allowance gates could not be verified — provider settlement stays DISABLED.",
    };
  }

  const reported = status.settlementMode.trim().toUpperCase();
  const suspicious = reported !== "DISABLED" || status.settlementEnabled === true;
  return {
    settlementMode: ALLOWANCE_SETTLEMENT_MODE,
    settlementEnabled: false,
    detail: suspicious
      ? "AllowanceSettlementMode stays DISABLED — provider payout claims remain withheld regardless of GraphQL echoes."
      : "AllowanceSettlementMode is DISABLED. Local reserve/consume/release ledger only; no provider settlement.",
  };
}
