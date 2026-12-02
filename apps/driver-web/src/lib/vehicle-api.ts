import {
  interpretVehicleCatalogueStatus,
  interpretDriverVehicles,
  type DriverVehicleLike,
  type VehicleCatalogueStatusLike,
} from "./vehicle-profile-policy";

export type DriverVehiclesSnapshot =
  | {
      state: "live";
      vehicles: DriverVehicleLike[];
      catalogue: VehicleCatalogueStatusLike;
      interpretation: ReturnType<typeof interpretDriverVehicles>;
      catalogueInterpretation: ReturnType<typeof interpretVehicleCatalogueStatus>;
    }
  | {
      state: "unavailable";
      message: string;
      interpretation: ReturnType<typeof interpretDriverVehicles>;
      catalogueInterpretation: ReturnType<typeof interpretVehicleCatalogueStatus>;
    };

const VEHICLES_QUERY = `
  query DriverVehicleProfile($organizationId: ID!) {
    vehicleCatalogueStatus(organizationId: $organizationId) {
      catalogueMode
      verifiedCataloguePromotionEnabled
      chargeCurveClaimAllowed
      arrivalRangeClaimAllowed
    }
    driverVehicles(organizationId: $organizationId) {
      id
      organizationId
      driverSubjectId
      displayName
      connectorStandard
      powerType
      catalogueEntryId
      attributeSource
      isDefault
      status
      createdAt
      updatedAt
    }
  }
`;

function envAuthHeaders(): Record<string, string> {
  const token =
    typeof process !== "undefined" && process.env?.STATION_GRAPHQL_AUTHORIZATION
      ? process.env.STATION_GRAPHQL_AUTHORIZATION.trim()
      : "";
  if (!token) return {};
  return { Authorization: token.startsWith("Bearer ") ? token : `Bearer ${token}` };
}

function parseVehicle(value: unknown): DriverVehicleLike | null {
  if (value === null || typeof value !== "object" || Array.isArray(value)) return null;
  const node = value as Record<string, unknown>;
  if (
    typeof node.id !== "string" ||
    typeof node.organizationId !== "string" ||
    typeof node.driverSubjectId !== "string" ||
    typeof node.displayName !== "string" ||
    typeof node.attributeSource !== "string" ||
    typeof node.isDefault !== "boolean" ||
    typeof node.status !== "string" ||
    !(node.connectorStandard === null || typeof node.connectorStandard === "string") ||
    !(node.powerType === null || typeof node.powerType === "string") ||
    !(node.catalogueEntryId === null || typeof node.catalogueEntryId === "string")
  ) {
    return null;
  }
  return {
    id: node.id,
    organizationId: node.organizationId,
    driverSubjectId: node.driverSubjectId,
    displayName: node.displayName,
    connectorStandard: node.connectorStandard,
    powerType: node.powerType,
    catalogueEntryId: node.catalogueEntryId,
    attributeSource: node.attributeSource,
    isDefault: node.isDefault,
    status: node.status,
  };
}

function parseCatalogue(value: unknown): VehicleCatalogueStatusLike | null {
  if (value === null || typeof value !== "object" || Array.isArray(value)) return null;
  const node = value as Record<string, unknown>;
  if (
    typeof node.catalogueMode !== "string" ||
    typeof node.verifiedCataloguePromotionEnabled !== "boolean" ||
    typeof node.chargeCurveClaimAllowed !== "boolean" ||
    typeof node.arrivalRangeClaimAllowed !== "boolean"
  ) {
    return null;
  }
  return {
    catalogueMode: node.catalogueMode,
    verifiedCataloguePromotionEnabled: node.verifiedCataloguePromotionEnabled,
    chargeCurveClaimAllowed: node.chargeCurveClaimAllowed,
    arrivalRangeClaimAllowed: node.arrivalRangeClaimAllowed,
  };
}

/**
 * DRV-03 vehicle profile fetch. Verified catalogue + charge/range claims stay gated.
 */
export async function getDriverVehicles(input?: {
  organizationId?: string | null;
  authHeaders?: Record<string, string>;
}): Promise<DriverVehiclesSnapshot> {
  const emptyInterp = interpretDriverVehicles(null);
  const emptyCatalogue = interpretVehicleCatalogueStatus(null);
  const organizationId = input?.organizationId?.trim() || "";
  if (!organizationId) {
    return {
      state: "unavailable",
      message: "Organization is required for vehicle profile.",
      interpretation: emptyInterp,
      catalogueInterpretation: emptyCatalogue,
    };
  }

  const endpoint =
    typeof process !== "undefined" && process.env?.STATION_GRAPHQL_URL
      ? process.env.STATION_GRAPHQL_URL.trim()
      : "";
  if (!endpoint) {
    return {
      state: "unavailable",
      message: "Station API is not configured.",
      interpretation: emptyInterp,
      catalogueInterpretation: emptyCatalogue,
    };
  }

  try {
    const response = await fetch(endpoint, {
      method: "POST",
      headers: {
        "Content-Type": "application/json",
        ...(input?.authHeaders && Object.keys(input.authHeaders).length > 0
          ? input.authHeaders
          : envAuthHeaders()),
      },
      body: JSON.stringify({
        query: VEHICLES_QUERY,
        variables: { organizationId },
      }),
      cache: "no-store",
      signal: AbortSignal.timeout(5000),
    });

    if (!response.ok) {
      return {
        state: "unavailable",
        message: `Station API returned HTTP ${response.status}.`,
        interpretation: emptyInterp,
        catalogueInterpretation: emptyCatalogue,
      };
    }

    const payload = (await response.json()) as {
      data?: {
        driverVehicles?: unknown;
        vehicleCatalogueStatus?: unknown;
      };
      errors?: Array<{ message?: string }>;
    };

    if (
      payload.errors?.length ||
      !payload.data ||
      !Array.isArray(payload.data.driverVehicles) ||
      payload.data.vehicleCatalogueStatus == null
    ) {
      return {
        state: "unavailable",
        message: "Vehicle profile could not be loaded.",
        interpretation: emptyInterp,
        catalogueInterpretation: emptyCatalogue,
      };
    }

    const vehicles = payload.data.driverVehicles
      .map(parseVehicle)
      .filter((row): row is DriverVehicleLike => row !== null);
    if (vehicles.length !== payload.data.driverVehicles.length) {
      return {
        state: "unavailable",
        message: "Vehicle profile payload was malformed.",
        interpretation: emptyInterp,
        catalogueInterpretation: emptyCatalogue,
      };
    }

    const catalogue = parseCatalogue(payload.data.vehicleCatalogueStatus);
    if (!catalogue) {
      return {
        state: "unavailable",
        message: "Vehicle catalogue status was malformed.",
        interpretation: emptyInterp,
        catalogueInterpretation: emptyCatalogue,
      };
    }

    return {
      state: "live",
      vehicles,
      catalogue,
      interpretation: interpretDriverVehicles(vehicles),
      catalogueInterpretation: interpretVehicleCatalogueStatus(catalogue),
    };
  } catch {
    return {
      state: "unavailable",
      message: "Vehicle profile request failed.",
      interpretation: emptyInterp,
      catalogueInterpretation: emptyCatalogue,
    };
  }
}
