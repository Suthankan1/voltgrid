import type { FraudRiskFlag, FraudRiskSnapshot } from "./fraud-risk-api";
import {
  interpretFraudRiskStatus,
  type FraudRiskGateInterpretation,
} from "./fraud-risk-policy";

export type FraudRiskAvailability = "live" | "unavailable" | "empty";

export type FraudRiskFlagPresentation = {
  id: string;
  signalType: FraudRiskFlag["signalType"];
  reviewStatus: FraudRiskFlag["reviewStatus"];
  subjectType: string;
  subjectId: string;
  operationRef: string;
  explanation: string;
  evidenceRedacted: string;
  createdAt: string;
  adverseActionApplied: boolean;
  adverseActionClaimHonest: boolean;
};

export type FraudRiskPresentationModel = {
  availability: FraudRiskAvailability;
  errorMessage: string | null;
  riskGate: FraudRiskGateInterpretation;
  queuedCount: number | null;
  items: FraudRiskFlagPresentation[];
};

function toItem(flag: FraudRiskFlag): FraudRiskFlagPresentation {
  return {
    id: flag.id,
    signalType: flag.signalType,
    reviewStatus: flag.reviewStatus,
    subjectType: flag.subjectType,
    subjectId: flag.subjectId,
    operationRef: flag.operationRef,
    explanation: flag.explanation,
    evidenceRedacted: flag.evidenceRedacted,
    createdAt: flag.createdAt,
    adverseActionApplied: flag.adverseActionApplied,
    adverseActionClaimHonest: flag.adverseActionApplied === false,
  };
}

/**
 * Builds ADM-04 fraud risk queue presentation without enabling adverse actions.
 */
export function buildFraudRiskModel(
  snapshot: FraudRiskSnapshot,
): FraudRiskPresentationModel {
  if (snapshot.state === "unavailable") {
    return {
      availability: "unavailable",
      errorMessage: snapshot.message,
      riskGate: interpretFraudRiskStatus(null),
      queuedCount: null,
      items: [],
    };
  }

  const riskGate = interpretFraudRiskStatus(snapshot.status);
  if (snapshot.flags.length === 0) {
    return {
      availability: "empty",
      errorMessage: null,
      riskGate,
      queuedCount: 0,
      items: [],
    };
  }

  return {
    availability: "live",
    errorMessage: null,
    riskGate,
    queuedCount: snapshot.flags.filter((f) => f.reviewStatus === "QUEUED").length,
    items: snapshot.flags.map(toItem),
  };
}
