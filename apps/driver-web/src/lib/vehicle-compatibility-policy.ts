/**
 * DRV-03 vehicle compatibility policy.
 * Unknown is not zero; never claim charge curve, range, or guaranteed speed.
 */

export type CompatibilityDecision = "COMPATIBLE" | "INCOMPATIBLE" | "UNKNOWN";
export type VehicleCatalogueMode = "UNVERIFIED_ONLY";

export const VEHICLE_CATALOGUE_MODE: VehicleCatalogueMode = "UNVERIFIED_ONLY";

export function mayUseVerifiedCatalogue(): boolean {
  return VEHICLE_CATALOGUE_MODE !== "UNVERIFIED_ONLY";
}

export function mayClaimChargeCurveOrRange(): boolean {
  return false;
}

export function evaluateCompatibility(input: {
  vehicleConnectorStandard?: string | null;
  vehiclePowerType?: "AC" | "DC" | null;
  evseConnectorStandard?: string | null;
  evsePowerType?: "AC" | "DC" | null;
}): CompatibilityDecision {
  const vehicleStandard = normalize(input.vehicleConnectorStandard);
  const evseStandard = normalize(input.evseConnectorStandard);
  const vehiclePower = input.vehiclePowerType ?? null;
  const evsePower = input.evsePowerType ?? null;

  const standardKnown = vehicleStandard != null && evseStandard != null;
  const powerKnown = vehiclePower != null && evsePower != null;

  if (!standardKnown && !powerKnown) return "UNKNOWN";
  if (standardKnown && vehicleStandard !== evseStandard) return "INCOMPATIBLE";
  if (powerKnown && vehiclePower !== evsePower) return "INCOMPATIBLE";
  if (standardKnown && powerKnown) return "COMPATIBLE";
  return "UNKNOWN";
}

function normalize(value?: string | null): string | null {
  if (value == null || value.trim() === "") return null;
  return value.trim().toUpperCase();
}
