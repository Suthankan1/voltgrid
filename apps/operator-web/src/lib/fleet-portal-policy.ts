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
