/**
 * INT-02 roaming settlement policy.
 * Live partner settlement/export stays disabled.
 */

export type RoamingSettlementMode = "DISABLED";

export const ROAMING_SETTLEMENT_MODE: RoamingSettlementMode = "DISABLED";

export function maySettleLiveWithPartner(): boolean {
  return ROAMING_SETTLEMENT_MODE !== "DISABLED";
}

export function mayExportOrPayPartner(): boolean {
  return false;
}

export type RoamingSettlementStatusLike = {
  settlementMode: string;
  exportMode: string;
  liveSettlementAllowed: boolean;
  partnerExportOrPayoutAllowed: boolean;
  sandboxReconcileAllowed: boolean;
};

export type RoamingSettlementGateInterpretation = {
  liveSettlementAllowed: boolean;
  partnerExportOrPayoutAllowed: boolean;
  sandboxReconcileAllowed: boolean;
  settlementModeLabel: RoamingSettlementMode;
  detail: string;
};

/**
 * Fail-closed INT-02 gate interpretation for operator UI.
 * GraphQL ENABLED claims still render as DISABLED.
 */
export function interpretRoamingSettlementStatus(
  status: RoamingSettlementStatusLike | null | undefined,
): RoamingSettlementGateInterpretation {
  if (!status) {
    return {
      liveSettlementAllowed: false,
      partnerExportOrPayoutAllowed: false,
      sandboxReconcileAllowed: false,
      settlementModeLabel: ROAMING_SETTLEMENT_MODE,
      detail:
        "Roaming settlement gates could not be verified — live partner settlement/export stays DISABLED.",
    };
  }

  const settlementReported = status.settlementMode.trim().toUpperCase();
  const exportReported = status.exportMode.trim().toUpperCase();
  const honest =
    settlementReported === "DISABLED" &&
    exportReported === "DISABLED" &&
    status.liveSettlementAllowed === false &&
    status.partnerExportOrPayoutAllowed === false;

  return {
    liveSettlementAllowed: false,
    partnerExportOrPayoutAllowed: false,
    sandboxReconcileAllowed: status.sandboxReconcileAllowed === true,
    settlementModeLabel: ROAMING_SETTLEMENT_MODE,
    detail: honest
      ? `Settlement/export DISABLED. Sandbox reconcile ${
          status.sandboxReconcileAllowed ? "allowed" : "blocked"
        }; live partner settlement and payout stay withheld.`
      : "RoamingSettlementMode/export stay DISABLED regardless of GraphQL claims — live partner settlement and payout withheld.",
  };
}
