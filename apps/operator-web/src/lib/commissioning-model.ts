import type { CommissioningCase, CommissioningSnapshot } from "./commissioning-api";
import {
  interpretCommissioningActivation,
  type CommissioningGateInterpretation,
} from "./commissioning-policy";

export type CommissioningAvailability = "live" | "unavailable" | "unconfigured" | "empty-history";

export type CommissioningCasePresentation = {
  id: string;
  caseKey: string;
  version: number;
  status: CommissioningCase["status"];
  checklistVersion: string;
  technicianUserId: string;
  reviewerUserId: string | null;
  capacityKw: number | null;
  createdAt: string;
  commercialActivationWired: boolean;
  commercialClaimHonest: boolean;
};

export type CommissioningPresentationModel = {
  availability: CommissioningAvailability;
  errorMessage: string | null;
  gate: CommissioningGateInterpretation;
  siteId: string | null;
  caseKey: string | null;
  activationAllowed: boolean | null;
  reasonCode: string | null;
  activationDetail: string | null;
  history: CommissioningCasePresentation[];
};

function toCase(item: CommissioningCase): CommissioningCasePresentation {
  return {
    id: item.id,
    caseKey: item.caseKey,
    version: item.version,
    status: item.status,
    checklistVersion: item.checklistVersion,
    technicianUserId: item.technicianUserId,
    reviewerUserId: item.reviewerUserId,
    capacityKw: item.capacityKw,
    createdAt: item.createdAt,
    commercialActivationWired: false,
    commercialClaimHonest: item.commercialActivationWired === false,
  };
}

/**
 * Builds HOST-02 commissioning presentation without wiring commercial activation.
 */
export function buildCommissioningModel(
  snapshot: CommissioningSnapshot,
): CommissioningPresentationModel {
  if (snapshot.state === "unconfigured") {
    return {
      availability: "unconfigured",
      errorMessage: snapshot.message,
      gate: interpretCommissioningActivation(null),
      siteId: null,
      caseKey: null,
      activationAllowed: null,
      reasonCode: null,
      activationDetail: null,
      history: [],
    };
  }

  if (snapshot.state === "unavailable") {
    return {
      availability: "unavailable",
      errorMessage: snapshot.message,
      gate: interpretCommissioningActivation(null),
      siteId: null,
      caseKey: null,
      activationAllowed: null,
      reasonCode: null,
      activationDetail: null,
      history: [],
    };
  }

  const gate = interpretCommissioningActivation(snapshot.activation);
  const history = snapshot.history.map(toCase);
  return {
    availability:
      snapshot.caseKey && history.length === 0 ? "empty-history" : "live",
    errorMessage: null,
    gate,
    siteId: snapshot.siteId,
    caseKey: snapshot.caseKey,
    activationAllowed: snapshot.activation.allowed,
    reasonCode: snapshot.activation.reasonCode,
    activationDetail: snapshot.activation.detail,
    history,
  };
}
