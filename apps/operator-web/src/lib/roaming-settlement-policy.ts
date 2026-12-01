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
