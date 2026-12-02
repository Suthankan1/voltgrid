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

export type PromotionStatusLike = {
  applicationMode: string;
  liveApplicationAllowed: boolean;
  sandboxPublishAllowed: boolean;
  historicBillMutationAllowed: boolean;
};

export type PromotionGateInterpretation = {
  applicationMode: PromotionApplicationMode;
  liveApplicationAllowed: boolean;
  sandboxPublishAllowed: boolean;
  historicBillMutationAllowed: boolean;
  detail: string;
};

/**
 * Fail-closed PAY-07 application gates for operator UI.
 * GraphQL ENABLED / mutation-allowed echoes still render as DISABLED / false.
 */
export function interpretPromotionStatus(
  status: PromotionStatusLike | null | undefined,
): PromotionGateInterpretation {
  if (!status) {
    return {
      applicationMode: PROMOTION_APPLICATION_MODE,
      liveApplicationAllowed: false,
      sandboxPublishAllowed: false,
      historicBillMutationAllowed: false,
      detail:
        "Promotion gates could not be verified — live session application stays DISABLED; historic bills stay immutable.",
    };
  }

  const reported = status.applicationMode.trim().toUpperCase();
  const suspicious =
    reported !== "DISABLED" ||
    status.liveApplicationAllowed === true ||
    status.historicBillMutationAllowed === true;

  return {
    applicationMode: PROMOTION_APPLICATION_MODE,
    liveApplicationAllowed: false,
    sandboxPublishAllowed: status.sandboxPublishAllowed === true,
    historicBillMutationAllowed: false,
    detail: suspicious
      ? "PromotionApplicationMode stays DISABLED — live apply and historic bill mutation remain withheld regardless of GraphQL echoes."
      : "PromotionApplicationMode is DISABLED. Sandbox publish may proceed; live session application and historic bill mutation stay withheld.",
  };
}
