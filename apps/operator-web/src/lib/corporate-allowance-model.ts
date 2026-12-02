import type { CorporateAllowanceSnapshot, FleetAllowanceRule } from "./corporate-allowance-api";
import {
  interpretCorporateAllowanceStatus,
  type CorporateAllowanceGateInterpretation,
} from "./corporate-allowance-policy";

export type CorporateAllowanceAvailability = "live" | "unavailable" | "empty" | "needs-fleet";

export type AllowanceRulePresentation = {
  id: string;
  version: number;
  status: string;
  scopeLabel: string;
  periodLabel: string;
  budgetLabel: string;
  createdAt: string;
};

export type CorporateAllowancePresentationModel = {
  availability: CorporateAllowanceAvailability;
  errorMessage: string | null;
  gate: CorporateAllowanceGateInterpretation;
  fleetId: string | null;
  ruleCount: number | null;
  items: AllowanceRulePresentation[];
};

function toRuleItem(rule: FleetAllowanceRule): AllowanceRulePresentation {
  const scope =
    rule.scopeId == null || rule.scopeId === ""
      ? rule.scopeType
      : `${rule.scopeType}:${rule.scopeId}`;
  return {
    id: rule.id,
    version: rule.version,
    status: rule.status,
    scopeLabel: scope,
    periodLabel: `${rule.periodStart} → ${rule.periodEnd} (${rule.periodTimezone})`,
    budgetLabel: `${rule.budgetMinor} ${rule.currency} (minor)`,
    createdAt: rule.createdAt,
  };
}

/**
 * Builds FLT-02 allowance presentation without inventing provider settlement.
 */
export function buildCorporateAllowanceModel(
  snapshot: CorporateAllowanceSnapshot,
): CorporateAllowancePresentationModel {
  if (snapshot.state === "unavailable") {
    return {
      availability: "unavailable",
      errorMessage: snapshot.message,
      gate: interpretCorporateAllowanceStatus(null),
      fleetId: null,
      ruleCount: null,
      items: [],
    };
  }

  const gate = interpretCorporateAllowanceStatus(snapshot.status);
  if (!snapshot.fleetId) {
    return {
      availability: "needs-fleet",
      errorMessage: null,
      gate,
      fleetId: null,
      ruleCount: null,
      items: [],
    };
  }

  if (snapshot.rules.length === 0) {
    return {
      availability: "empty",
      errorMessage: null,
      gate,
      fleetId: snapshot.fleetId,
      ruleCount: 0,
      items: [],
    };
  }

  return {
    availability: "live",
    errorMessage: null,
    gate,
    fleetId: snapshot.fleetId,
    ruleCount: snapshot.rules.length,
    items: snapshot.rules.map(toRuleItem),
  };
}
