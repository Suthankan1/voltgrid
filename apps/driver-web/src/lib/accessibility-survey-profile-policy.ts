/**
 * DRV-11 accessibility survey presentation policy.
 * Inference stays DISABLED; UNKNOWN must never display as inaccessible / VERIFIED_NO.
 */

import {
  ACCESSIBILITY_INFERENCE_MODE,
  mayInferAccessibilityFromPhoto,
  treatUnknownAsInaccessible,
  type AccessibilityAttributeValue,
} from "./accessibility-discovery-policy";

export type AccessibilitySurveyStatusGateLike = {
  inferenceMode: string;
  inferenceAllowed: boolean;
  surveyRecordingAllowed: boolean;
  unknownDistinctFromNo: boolean;
};

export type SiteAccessibilitySurveyLike = {
  id: string;
  organizationId: string;
  siteId: string;
  surveyAt: string;
  source: string;
  surveyedBy: string;
  wheelchairAccess: AccessibilityAttributeValue;
  accessibleParking: AccessibilityAttributeValue;
  connectorReach: AccessibilityAttributeValue;
  approachPath: AccessibilityAttributeValue;
  lighting: AccessibilityAttributeValue;
  assistanceAvailable: AccessibilityAttributeValue;
  notes: string | null;
  status: string;
  stale: boolean;
  createdAt: string;
};

export type AccessibilityGateInterpretation = {
  inferenceMode: typeof ACCESSIBILITY_INFERENCE_MODE;
  inferenceAllowed: boolean;
  surveyRecordingAllowed: boolean;
  unknownDistinctFromNo: boolean;
  detail: string;
};

export function interpretAccessibilitySurveyGate(
  status: AccessibilitySurveyStatusGateLike | null | undefined,
): AccessibilityGateInterpretation {
  return {
    inferenceMode: ACCESSIBILITY_INFERENCE_MODE,
    inferenceAllowed: false,
    surveyRecordingAllowed: status?.surveyRecordingAllowed === true,
    unknownDistinctFromNo: true,
    detail:
      "Accessibility inference DISABLED. UNKNOWN stays distinct from VERIFIED_NO; photo/charger-type inference is never claimed.",
  };
}

export function interpretVerifiedAccessibleSites(
  surveys: SiteAccessibilitySurveyLike[] | null | undefined,
): { count: number; detail: string } {
  if (!surveys) {
    return { count: 0, detail: "Verified accessibility list unavailable." };
  }
  return {
    count: surveys.length,
    detail:
      surveys.length === 0
        ? "No verified wheelchair-accessible sites. UNKNOWN sites are excluded, not treated as inaccessible."
        : `${surveys.length} verified wheelchair-accessible site${surveys.length === 1 ? "" : "s"}. Inference stays DISABLED.`,
  };
}

export function surveyDisplayFlags(survey: SiteAccessibilitySurveyLike): {
  wheelchairLabel: string;
  unknownTreatedAsNo: boolean;
  inferenceClaimed: boolean;
  staleLabel: string;
} {
  const wheelchair = survey.wheelchairAccess;
  const unknownTreatedAsNo = treatUnknownAsInaccessible(wheelchair);
  return {
    wheelchairLabel:
      wheelchair === "VERIFIED_YES"
        ? "Wheelchair VERIFIED_YES"
        : wheelchair === "VERIFIED_NO"
          ? "Wheelchair VERIFIED_NO"
          : "Wheelchair UNKNOWN (not treated as no)",
    unknownTreatedAsNo,
    inferenceClaimed: mayInferAccessibilityFromPhoto(),
    staleLabel: survey.stale ? "Stale survey" : "Current survey",
  };
}
