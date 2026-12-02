import type { SolarBessPlan, SolarBessSnapshot } from "./solar-bess-api";
import {
  interpretSolarBessStatus,
  type SolarBessGateInterpretation,
} from "./solar-bess-policy";

export type SolarBessAvailability = "live" | "unavailable" | "empty" | "needs-site";

export type SolarBessPlanPresentation = {
  id: string;
  status: string;
  snapshotId: string;
  targetBatteryLabel: string;
  expectedGridLabel: string;
  rationale: string;
  respectsBounds: boolean;
  liveDispatchAuthorizedClaim: boolean;
  liveDispatchAuthorizedHonest: boolean;
  createdAt: string;
};

export type SolarBessPresentationModel = {
  availability: SolarBessAvailability;
  errorMessage: string | null;
  gate: SolarBessGateInterpretation;
  siteId: string | null;
  planCount: number | null;
  plans: SolarBessPlanPresentation[];
};

function toPlan(plan: SolarBessPlan): SolarBessPlanPresentation {
  return {
    id: plan.id,
    status: plan.status,
    snapshotId: plan.snapshotId,
    targetBatteryLabel: `${plan.targetBatteryPowerWatts} W`,
    expectedGridLabel: `${plan.expectedGridImportWatts} W`,
    rationale: plan.rationale,
    respectsBounds:
      plan.respectsBatteryBounds &&
      plan.respectsInverterLimits &&
      plan.respectsGridImportCap,
    liveDispatchAuthorizedClaim: plan.liveDispatchAuthorized,
    liveDispatchAuthorizedHonest: false,
    createdAt: plan.createdAt,
  };
}

/**
 * Builds ENR-03 solar/BESS presentation without enabling live inverter dispatch.
 */
export function buildSolarBessModel(
  snapshot: SolarBessSnapshot,
): SolarBessPresentationModel {
  if (snapshot.state === "unavailable") {
    return {
      availability: "unavailable",
      errorMessage: snapshot.message,
      gate: interpretSolarBessStatus(null),
      siteId: null,
      planCount: null,
      plans: [],
    };
  }

  const gate = interpretSolarBessStatus(snapshot.status);
  if (!snapshot.siteId) {
    return {
      availability: "needs-site",
      errorMessage: null,
      gate,
      siteId: null,
      planCount: null,
      plans: [],
    };
  }

  if (snapshot.plans.length === 0) {
    return {
      availability: "empty",
      errorMessage: null,
      gate,
      siteId: snapshot.siteId,
      planCount: 0,
      plans: [],
    };
  }

  return {
    availability: "live",
    errorMessage: null,
    gate,
    siteId: snapshot.siteId,
    planCount: snapshot.plans.length,
    plans: snapshot.plans.map(toPlan),
  };
}
