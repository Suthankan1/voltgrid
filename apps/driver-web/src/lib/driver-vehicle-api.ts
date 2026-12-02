import {
  mayClaimChargeCurveOrRange,
  mayUseVerifiedCatalogue,
  VEHICLE_CATALOGUE_MODE,
} from "./vehicle-compatibility-policy";

export type VehicleCatalogueStatus = {
  catalogueMode: string;
  verifiedCataloguePromotionEnabled: boolean;
  chargeCurveClaimAllowed: boolean;
  arrivalRangeClaimAllowed: boolean;
};

export type DriverVehicle = {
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
  createdAt: string;
  updatedAt: string;
};

export type DriverVehiclesSnapshot =
  | {
      state: "live";
      catalogue: VehicleCatalogueStatus;
      vehicles: DriverVehicle[];
      mayUseVerifiedCatalogue: boolean;
      mayClaimChargeCurveOrRange: boolean;
    }
  | {
      state: "unavailable";
      message: string;
      mayUseVerifiedCatalogue: boolean;
      mayClaimChargeCurveOrRange: boolean;
    }
  | {
      state: "unconfigured";
      message: string;
      mayUseVerifiedCatalogue: boolean;
      mayClaimChargeCurveOrRange: boolean;
    };

const VEHICLES_QUERY = `
  query DriverVehiclesAndCatalogue($organizationId: ID!) {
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

function authHeaders(): Record<string, string> {
  const token =
    typeof process !== "undefined" && process.env?.STATION_GRAPHQL_AUTHORIZATION
      ? process.env.STATION_GRAPHQL_AUTHORIZATION.trim()
      : "";
  if (!token) return {};
  return { Authorization: token.startsWith("Bearer ") ? token : `Bearer ${token}` };
}

function parseCatalogue(value: unknown): VehicleCatalogueStatus | null {
  if (value === null || typeof value !== "object" || Array.isArray(value)) return null;
  const row = value as Record<string, unknown>;
  if (
    typeof row.catalogueMode !== "string" ||
    typeof row.verifiedCataloguePromotionEnabled !== "boolean" ||
    typeof row.chargeCurveClaimAllowed !== "boolean" ||
    typeof row.arrivalRangeClaimAllowed !== "boolean"
  ) {
    return null;
  }
  return {
    catalogueMode: row.catalogueMode,
    verifiedCataloguePromotionEnabled: row.verifiedCataloguePromotionEnabled,
    chargeCurveClaimAllowed: row.chargeCurveClaimAllowed,
    arrivalRangeClaimAllowed: row.arrivalRangeClaimAllowed,
  };
}

function parseVehicle(value: unknown): DriverVehicle | null {
  if (value === null || typeof value !== "object" || Array.isArray(value)) return null;
  const row = value as Record<string, unknown>;
  if (
    typeof row.id !== "string" ||
    typeof row.organizationId !== "string" ||
    typeof row.driverSubjectId !== "string" ||
    typeof row.displayName !== "string" ||
    typeof row.attributeSource !== "string" ||
    typeof row.isDefault !== "boolean" ||
    typeof row.status !== "string" ||
    typeof row.createdAt !== "string" ||
    typeof row.updatedAt !== "string" ||
    !(row.connectorStandard === null || typeof row.connectorStandard === "string") ||
    !(row.powerType === null || typeof row.powerType === "string") ||
    !(row.catalogueEntryId === null || typeof row.catalogueEntryId === "string")
  ) {
    return null;
  }
  return {
    id: row.id,
    organizationId: row.organizationId,
    driverSubjectId: row.driverSubjectId,
    displayName: row.displayName,
    connectorStandard: row.connectorStandard,
    powerType: row.powerType,
    catalogueEntryId: row.catalogueEntryId,
    attributeSource: row.attributeSource,
    isDefault: row.isDefault,
    status: row.status,
    createdAt: row.createdAt,
    updatedAt: row.updatedAt,
  };
}

/**
 * DRV-03 driverVehicles + vehicleCatalogueStatus fetch.
 * Catalogue stays UNVERIFIED_ONLY; charge curve / arrival range claims stay false.
 */
export async function getDriverVehicles(input?: {
  organizationId?: string | null;
}): Promise<DriverVehiclesSnapshot> {
  const gates = {
    mayUseVerifiedCatalogue: mayUseVerifiedCatalogue(),
    mayClaimChargeCurveOrRange: mayClaimChargeCurveOrRange(),
  };
  const organizationId =
    (typeof input?.organizationId === "string" ? input.organizationId.trim() : "") ||
    (typeof process !== "undefined" && process.env?.DRIVER_ORGANIZATION_ID
      ? process.env.DRIVER_ORGANIZATION_ID.trim()
      : "");
  if (!organizationId) {
    return {
      state: "unconfigured",
      message: "DRIVER_ORGANIZATION_ID is required to list vehicles.",
      ...gates,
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
      ...gates,
    };
  }

  try {
    const response = await fetch(endpoint, {
      method: "POST",
      headers: {
        "Content-Type": "application/json",
        ...authHeaders(),
      },
      body: JSON.stringify({
        query: VEHICLES_QUERY,
        variables: { organizationId },
      }),
      cache: "no-store",
      signal: AbortSignal.timeout(8000),
    });
    if (!response.ok) {
      return {
        state: "unavailable",
        message: `Station GraphQL HTTP ${response.status}`,
        ...gates,
      };
    }
    const payload = (await response.json()) as {
      data?: {
        vehicleCatalogueStatus?: unknown;
        driverVehicles?: unknown;
      };
      errors?: Array<{ message?: string }>;
    };
    if (payload.errors?.length) {
      return {
        state: "unavailable",
        message: payload.errors.map(e => e.message ?? "GraphQL error").join("; "),
        ...gates,
      };
    }
    const catalogue = parseCatalogue(payload.data?.vehicleCatalogueStatus);
    if (!catalogue || !Array.isArray(payload.data?.driverVehicles)) {
      return {
        state: "unavailable",
        message: "Invalid driver vehicle payload",
        ...gates,
      };
    }
    // Fail closed if Station claims verified promotion / curve / range while shell stays gated.
    if (
      catalogue.catalogueMode !== VEHICLE_CATALOGUE_MODE ||
      catalogue.verifiedCataloguePromotionEnabled ||
      catalogue.chargeCurveClaimAllowed ||
      catalogue.arrivalRangeClaimAllowed
    ) {
      return {
        state: "unavailable",
        message:
          "Refusing suspicious vehicle catalogue enablement while UNVERIFIED_ONLY gate stays on.",
        ...gates,
      };
    }
    const vehicles: DriverVehicle[] = [];
    for (const raw of payload.data.driverVehicles) {
      const parsed = parseVehicle(raw);
      if (!parsed) {
        return {
          state: "unavailable",
          message: "Invalid driverVehicles row",
          ...gates,
        };
      }
      vehicles.push(parsed);
    }
    return {
      state: "live",
      catalogue,
      vehicles,
      ...gates,
    };
  } catch (error) {
    return {
      state: "unavailable",
      message: error instanceof Error ? error.message : "Station GraphQL unreachable",
      ...gates,
    };
  }
}
