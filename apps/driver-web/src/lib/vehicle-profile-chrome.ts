import type { DriverVehiclesSnapshot } from "./vehicle-api";

export type VehicleProfileChromeModel = {
  title: string;
  availability: "live" | "empty" | "unavailable";
  gateDetail: string;
  message: string | null;
  emptyTitle: string;
  emptyDescription: string;
  verifiedCatalogueAllowed: boolean;
  chargeCurveClaimAllowed: boolean;
  arrivalRangeClaimAllowed: boolean;
  items: Array<{
    id: string;
    displayName: string;
    connectorStandard: string;
    powerType: string;
    attributeSource: string;
    isDefault: boolean;
    status: string;
  }>;
};

export function buildVehicleProfileChromeModel(
  snapshot: DriverVehiclesSnapshot | null | undefined,
): VehicleProfileChromeModel {
  const base = {
    title: "Vehicles",
    verifiedCatalogueAllowed: false,
    chargeCurveClaimAllowed: false,
    arrivalRangeClaimAllowed: false,
    emptyTitle: "No vehicles yet",
    emptyDescription:
      "Add a user-declared vehicle after sign-in. Verified catalogue promotion and charge/range claims stay DISABLED.",
  };

  if (!snapshot || snapshot.state === "unavailable") {
    return {
      ...base,
      availability: "unavailable",
      gateDetail: snapshot?.catalogueInterpretation.detail ?? "Vehicle profile pending.",
      message: snapshot?.message ?? "Vehicle profile could not be loaded.",
      items: [],
    };
  }

  const catalogue = snapshot.catalogueInterpretation;
  const items = snapshot.interpretation.vehicleCount === 0
    ? []
    : snapshot.vehicles
        .filter((row) => row.status === "ACTIVE")
        .map((row) => ({
          id: row.id,
          displayName: row.displayName,
          connectorStandard: row.connectorStandard?.trim() || "Unknown",
          powerType: row.powerType?.trim() || "Unknown",
          attributeSource: row.attributeSource,
          isDefault: row.isDefault,
          status: row.status,
        }));

  if (items.length === 0) {
    return {
      ...base,
      availability: "empty",
      gateDetail: `${catalogue.detail} ${snapshot.interpretation.detail}`.trim(),
      message: null,
      items: [],
    };
  }

  return {
    ...base,
    availability: "live",
    gateDetail: `${catalogue.detail} ${snapshot.interpretation.detail}`.trim(),
    message: null,
    items,
  };
}
