/**
 * FLT-01 fleet/depot portal policy.
 * Finance/cost stay disabled; readiness never invented without telemetry.
 */

export type FleetFinanceViewMode = "DISABLED";

export const FLEET_FINANCE_VIEW_MODE: FleetFinanceViewMode = "DISABLED";

export function mayShowFleetFinanceViews(): boolean {
  return FLEET_FINANCE_VIEW_MODE !== "DISABLED";
}

export function mayInventVehicleReadiness(): boolean {
  return false;
}

export type FleetPortalStatusLike = {
  financeViewMode: string;
  financeViewsEnabled: boolean;
  readinessClaimAllowed: boolean;
};

export type FleetPortalGateInterpretation = {
  financeViewsAllowed: boolean;
  readinessClaimAllowed: boolean;
  financeModeLabel: string;
  detail: string;
};

/**
 * Fail-closed FLT-01 portal gates for operator UI.
 * GraphQL ENABLED finance/readiness claims still render as DISABLED.
 */
export function interpretFleetPortalStatus(
  status: FleetPortalStatusLike | null | undefined,
): FleetPortalGateInterpretation {
  if (!status) {
    return {
      financeViewsAllowed: false,
      readinessClaimAllowed: false,
      financeModeLabel: "DISABLED",
      detail:
        "Fleet portal gates could not be verified — finance views and readiness claims stay DISABLED.",
    };
  }

  const reported = status.financeViewMode.trim().toUpperCase();
  const honestDisabled = reported === "DISABLED";
  if (
    !honestDisabled ||
    status.financeViewsEnabled ||
    status.readinessClaimAllowed
  ) {
    return {
      financeViewsAllowed: false,
      readinessClaimAllowed: false,
      financeModeLabel: "DISABLED",
      detail:
        "FleetFinanceViewMode stays DISABLED — finance views and invented readiness claims remain withheld regardless of GraphQL claims.",
    };
  }

  return {
    financeViewsAllowed: false,
    readinessClaimAllowed: false,
    financeModeLabel: "DISABLED",
    detail:
      "FleetFinanceViewMode is DISABLED. Fleet list is read-only for pilot triage; readiness SoC is never invented from MISSING/STALE telemetry.",
  };
}

export type FleetAssignment = {
  organizationId: string;
  fleetId: string;
  vehicleId: string;
  effectiveTo?: string | null;
};

export function filterVehiclesForFleet(
  assignments: FleetAssignment[],
  organizationId: string,
  fleetId: string
): string[] {
  const active = assignments.filter(
    (a) =>
      a.organizationId === organizationId &&
      a.fleetId === fleetId &&
      (a.effectiveTo == null || a.effectiveTo === "")
  );
  return [...new Set(active.map((a) => a.vehicleId))];
}
