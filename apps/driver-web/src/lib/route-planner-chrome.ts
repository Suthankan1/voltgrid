import type { RoutePlannerSnapshot } from "./route-planner-api";

export type RoutePlannerChromeModel = {
  title: string;
  availability: "live" | "empty" | "unavailable";
  gateDetail: string;
  message: string | null;
  liveProviderAllowed: boolean;
  arrivalSocGuaranteed: boolean;
  chargerAvailabilityGuaranteed: boolean;
  emptyTitle: string;
  emptyDescription: string;
  plan: {
    id: string;
    status: string;
    originLabel: string;
    destLabel: string;
    uncertaintyNote: string;
    createdAt: string;
    arrivalSocClaim: boolean;
    chargerAvailabilityClaim: boolean;
    stops: Array<{
      id: string;
      sequenceNo: number;
      stationId: string | null;
      freshnessStatus: string;
      coordinateLabel: string;
      estimatedStopMinutes: number | null;
    }>;
  } | null;
};

export function buildRoutePlannerChromeModel(
  snapshot: RoutePlannerSnapshot | null | undefined,
): RoutePlannerChromeModel {
  const base = {
    title: "Route planner",
    liveProviderAllowed: false,
    arrivalSocGuaranteed: false,
    chargerAvailabilityGuaranteed: false,
    emptyTitle: "No plan selected",
    emptyDescription:
      "Enter the ID of a synthetic route plan. Licensed routing provider stays DISABLED; arrival SoC and charger availability are never guaranteed.",
  };

  if (!snapshot || snapshot.state === "unavailable") {
    return {
      ...base,
      availability: "unavailable",
      gateDetail: snapshot?.gateInterpretation.detail ?? "Route planner gates pending.",
      message: snapshot?.message ?? "Route planner could not be loaded.",
      plan: null,
    };
  }

  if (!snapshot.plan) {
    return {
      ...base,
      availability: "empty",
      gateDetail: `${snapshot.gateInterpretation.detail} ${snapshot.interpretation.detail}`.trim(),
      message: null,
      plan: null,
    };
  }

  const plan = snapshot.plan;
  return {
    ...base,
    availability: "live",
    gateDetail: `${snapshot.gateInterpretation.detail} ${snapshot.interpretation.detail}`.trim(),
    message: null,
    plan: {
      id: plan.id,
      status: snapshot.interpretation.status,
      originLabel: `${plan.originLat},${plan.originLon}`,
      destLabel: `${plan.destLat},${plan.destLon}`,
      uncertaintyNote: plan.uncertaintyNote,
      createdAt: plan.createdAt,
      arrivalSocClaim: snapshot.interpretation.arrivalSocClaim,
      chargerAvailabilityClaim: snapshot.interpretation.chargerAvailabilityClaim,
      stops: plan.stops.map(stop => ({
        id: stop.id,
        sequenceNo: stop.sequenceNo,
        stationId: stop.stationId,
        freshnessStatus: stop.freshnessStatus,
        coordinateLabel: `${stop.stopLat},${stop.stopLon}`,
        estimatedStopMinutes: stop.estimatedStopMinutes,
      })),
    },
  };
}
