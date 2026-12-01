/**
 * PAY-07 promotions policy.
 * Live application to sessions stays disabled.
 */

export type PromotionApplicationMode = "DISABLED";

export const PROMOTION_APPLICATION_MODE: PromotionApplicationMode = "DISABLED";

export function mayApplyLivePromotion(): boolean {
  return PROMOTION_APPLICATION_MODE !== "DISABLED";
}

export function mayMutateHistoricBills(): boolean {
  return false;
}

export function disclosurePresent(disclosureText: string): boolean {
  return disclosureText.trim().length > 0;
}
