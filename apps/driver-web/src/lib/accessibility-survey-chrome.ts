import type { AccessibilitySurveySnapshot } from "./accessibility-survey-api";
import { surveyDisplayFlags } from "./accessibility-survey-profile-policy";

export type AccessibilitySurveyChromeModel = {
  title: string;
  availability: "live" | "empty" | "unavailable";
  gateDetail: string;
  message: string | null;
  inferenceAllowed: boolean;
  unknownDistinctFromNo: boolean;
  includeStale: boolean;
  emptyTitle: string;
  emptyDescription: string;
  items: Array<{
    id: string;
    siteId: string;
    surveyAt: string;
    source: string;
    wheelchairLabel: string;
    accessibleParking: string;
    approachPath: string;
    staleLabel: string;
    unknownTreatedAsNo: boolean;
    inferenceClaimed: boolean;
  }>;
};

export function buildAccessibilitySurveyChromeModel(
  snapshot: AccessibilitySurveySnapshot | null | undefined,
): AccessibilitySurveyChromeModel {
  const base = {
    title: "Accessibility",
    inferenceAllowed: false,
    unknownDistinctFromNo: true,
    emptyTitle: "No verified accessible sites",
    emptyDescription:
      "Verified wheelchair-accessible list is empty. UNKNOWN sites are not shown and are never treated as inaccessible.",
  };

  if (!snapshot || snapshot.state === "unavailable") {
    return {
      ...base,
      availability: "unavailable",
      gateDetail: snapshot?.gateInterpretation.detail ?? "Accessibility gates pending.",
      message: snapshot?.message ?? "Accessibility surveys could not be loaded.",
      includeStale: snapshot?.includeStale ?? false,
      items: [],
    };
  }

  const items = snapshot.surveys.map((survey) => {
    const flags = surveyDisplayFlags(survey);
    return {
      id: survey.id,
      siteId: survey.siteId,
      surveyAt: survey.surveyAt,
      source: survey.source,
      wheelchairLabel: flags.wheelchairLabel,
      accessibleParking: survey.accessibleParking,
      approachPath: survey.approachPath,
      staleLabel: flags.staleLabel,
      unknownTreatedAsNo: flags.unknownTreatedAsNo,
      inferenceClaimed: flags.inferenceClaimed,
    };
  });

  if (items.length === 0) {
    return {
      ...base,
      availability: "empty",
      gateDetail: `${snapshot.gateInterpretation.detail} ${snapshot.interpretation.detail}`.trim(),
      message: null,
      includeStale: snapshot.includeStale,
      items: [],
    };
  }

  return {
    ...base,
    availability: "live",
    gateDetail: `${snapshot.gateInterpretation.detail} ${snapshot.interpretation.detail}`.trim(),
    message: null,
    includeStale: snapshot.includeStale,
    items,
  };
}
