import type { PromotionRule, PromotionSnapshot } from "./promotion-api";
import {
  disclosurePresent,
  interpretPromotionStatus,
  mayApplyLivePromotion,
  type PromotionGateInterpretation,
} from "./promotion-policy";

export type PromotionAvailability = "live" | "unavailable" | "empty";

export type PromotionRulePresentation = {
  id: string;
  kind: string;
  status: string;
  disclosureText: string;
  disclosureOk: boolean;
  percentOff: string | null;
  effectiveLabel: string;
  siteLabel: string;
  liveApplicationAuthorizedClaim: boolean;
  liveApplicationAuthorizedHonest: boolean;
  createdAt: string;
};

export type PromotionPresentationModel = {
  availability: PromotionAvailability;
  errorMessage: string | null;
  gate: PromotionGateInterpretation;
  ruleCount: number | null;
  items: PromotionRulePresentation[];
};

function toItem(rule: PromotionRule): PromotionRulePresentation {
  return {
    id: rule.id,
    kind: rule.kind,
    status: rule.status,
    disclosureText: rule.disclosureText,
    disclosureOk: disclosurePresent(rule.disclosureText),
    percentOff: rule.percentOff,
    effectiveLabel:
      rule.effectiveTo == null
        ? rule.effectiveFrom
        : `${rule.effectiveFrom} → ${rule.effectiveTo}`,
    siteLabel: rule.siteId ?? "organization",
    liveApplicationAuthorizedClaim: rule.liveApplicationAuthorized,
    liveApplicationAuthorizedHonest:
      mayApplyLivePromotion() && rule.liveApplicationAuthorized,
    createdAt: rule.createdAt,
  };
}

/**
 * Builds PAY-07 promotion presentation without inventing live apply
 * or historic bill mutation.
 */
export function buildPromotionModel(
  snapshot: PromotionSnapshot,
): PromotionPresentationModel {
  if (snapshot.state === "unavailable") {
    return {
      availability: "unavailable",
      errorMessage: snapshot.message,
      gate: interpretPromotionStatus(null),
      ruleCount: null,
      items: [],
    };
  }

  const gate = interpretPromotionStatus(snapshot.status);
  if (snapshot.rules.length === 0) {
    return {
      availability: "empty",
      errorMessage: null,
      gate,
      ruleCount: 0,
      items: [],
    };
  }

  return {
    availability: "live",
    errorMessage: null,
    gate,
    ruleCount: snapshot.rules.length,
    items: snapshot.rules.map(toItem),
  };
}
