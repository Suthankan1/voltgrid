/**
 * DRV-03 vehicle profile presentation policy.
 * Verified catalogue promotion and charge/range claims stay DISABLED.
 */

import {
  mayClaimChargeCurveOrRange,
  mayUseVerifiedCatalogue,
  VEHICLE_CATALOGUE_MODE,
} from "./vehicle-compatibility-policy";

export type DriverVehicleLike = {
  id: string;
  organizationId: string;
  driverSubjectId: string;
  displayName: string;
  connectorStandard: string | null;
  powerType: string | null;
  catalogueEntryId: string | null;
  attributeSource: string;
  isDefault: boolean;
  status: string;
};

export type VehicleCatalogueStatusLike = {
  catalogueMode: string;
  verifiedCataloguePromotionEnabled: boolean;
  chargeCurveClaimAllowed: boolean;
  arrivalRangeClaimAllowed: boolean;
};

export type VehicleCatalogueInterpretation = {
  catalogueMode: string;
  verifiedCatalogueAllowed: boolean;
  chargeCurveClaimAllowed: boolean;
  arrivalRangeClaimAllowed: boolean;
  detail: string;
};

export type DriverVehiclesInterpretation = {
  vehicleCount: number;
  defaultVehicleId: string | null;
  detail: string;
};

export function interpretVehicleCatalogueStatus(
  status: VehicleCatalogueStatusLike | null | undefined,
): VehicleCatalogueInterpretation {
  if (!status) {
    return {
      catalogueMode: VEHICLE_CATALOGUE_MODE,
      verifiedCatalogueAllowed: false,
      chargeCurveClaimAllowed: false,
      arrivalRangeClaimAllowed: false,
      detail: "Catalogue status unavailable. Verified promotion and charge/range claims stay DISABLED.",
    };
  }

  const verifiedAllowed =
    mayUseVerifiedCatalogue() && status.verifiedCataloguePromotionEnabled === true;
  const chargeAllowed =
    mayClaimChargeCurveOrRange() && status.chargeCurveClaimAllowed === true;
  const rangeAllowed =
    mayClaimChargeCurveOrRange() && status.arrivalRangeClaimAllowed === true;

  // Server may echo flags; UI still fail-closes to UNVERIFIED_ONLY / no claims.
  const mode =
    status.catalogueMode === "UNVERIFIED_ONLY" || !verifiedAllowed
      ? "UNVERIFIED_ONLY"
      : status.catalogueMode;

  return {
    catalogueMode: mode,
    verifiedCatalogueAllowed: false,
    chargeCurveClaimAllowed: false,
    arrivalRangeClaimAllowed: false,
    detail: `Catalogue mode ${mode}. Verified promotion ${
      verifiedAllowed ? "requested but withheld" : "DISABLED"
    }; charge curve ${chargeAllowed ? "requested but withheld" : "DISABLED"}; arrival range ${
      rangeAllowed ? "requested but withheld" : "DISABLED"
    }.`,
  };
}

export function interpretDriverVehicles(
  vehicles: DriverVehicleLike[] | null | undefined,
): DriverVehiclesInterpretation {
  if (!vehicles) {
    return {
      vehicleCount: 0,
      defaultVehicleId: null,
      detail: "Vehicle list unavailable.",
    };
  }
  const active = vehicles.filter((row) => row.status === "ACTIVE");
  const defaultVehicle = active.find((row) => row.isDefault) ?? null;
  return {
    vehicleCount: active.length,
    defaultVehicleId: defaultVehicle?.id ?? null,
    detail:
      active.length === 0
        ? "No user-declared vehicles. Compatibility stays UNKNOWN until both vehicle and EVSE metadata exist."
        : `${active.length} user-declared vehicle${active.length === 1 ? "" : "s"}. Charge curve and arrival range claims stay DISABLED.`,
  };
}
