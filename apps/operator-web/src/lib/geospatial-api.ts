import { getAuthHeaders } from "./auth";
import {
  DISABLED_GEOSPATIAL_GATE,
  interpretGeospatialGate,
  type GeospatialGateLike,
} from "./geospatial-policy";

export type SiteGeospatialRecord = {
  id: string;
  organizationId: string;
  name: string;
  status: string;
  latitude: number | null;
  longitude: number | null;
  coordinateSource: string | null;
  coordinatesVerifiedAt: string | null;
  timezone: string | null;
  entranceInstructions: string | null;
  amenitiesJson: string | null;
  accessibilityStatus: string;
  metadataVersion: number;
  createdAt: string;
};

export type GeospatialSnapshot =
  | {
      state: "live";
      gate: GeospatialGateLike;
      sites: SiteGeospatialRecord[];
    }
  | {
      state: "unavailable" | "missing";
      gate: GeospatialGateLike;
      message: string;
    };

const GEOSPATIAL_QUERY = `
  query OperatorSiteGeospatial($organizationId: ID!) {
    driverShellStatus(organizationId: $organizationId) {
      licensedMapTiles
    }
    sites(organizationId: $organizationId) {
      id
      organizationId
      name
      status
      createdAt
      latitude
      longitude
      coordinateSource
      coordinatesVerifiedAt
      timezone
      entranceInstructions
      amenitiesJson
      accessibilityStatus
      metadataVersion
    }
  }
`;

export function parseSiteGeospatial(value: unknown): SiteGeospatialRecord | null {
  if (value === null || typeof value !== "object" || Array.isArray(value)) {
    return null;
  }
  const node = value as Record<string, unknown>;
  if (
    typeof node.id !== "string" ||
    typeof node.organizationId !== "string" ||
    typeof node.name !== "string" ||
    typeof node.status !== "string" ||
    typeof node.accessibilityStatus !== "string" ||
    typeof node.metadataVersion !== "number" ||
    typeof node.createdAt !== "string"
  ) {
    return null;
  }
  const latitude =
    node.latitude === null || node.latitude === undefined
      ? null
      : typeof node.latitude === "number"
        ? node.latitude
        : null;
  const longitude =
    node.longitude === null || node.longitude === undefined
      ? null
      : typeof node.longitude === "number"
        ? node.longitude
        : null;
  if (
    (node.latitude !== null &&
      node.latitude !== undefined &&
      typeof node.latitude !== "number") ||
    (node.longitude !== null &&
      node.longitude !== undefined &&
      typeof node.longitude !== "number")
  ) {
    return null;
  }
  return {
    id: node.id,
    organizationId: node.organizationId,
    name: node.name,
    status: node.status,
    latitude,
    longitude,
    coordinateSource:
      typeof node.coordinateSource === "string" ? node.coordinateSource : null,
    coordinatesVerifiedAt:
      typeof node.coordinatesVerifiedAt === "string"
        ? node.coordinatesVerifiedAt
        : null,
    timezone: typeof node.timezone === "string" ? node.timezone : null,
    entranceInstructions:
      typeof node.entranceInstructions === "string"
        ? node.entranceInstructions
        : null,
    amenitiesJson:
      typeof node.amenitiesJson === "string" ? node.amenitiesJson : null,
    accessibilityStatus: node.accessibilityStatus,
    metadataVersion: node.metadataVersion,
    createdAt: node.createdAt,
  };
}

/**
 * Loads CORE-02 site geospatial inventory plus fail-closed map-tile gate.
 */
export async function getSiteGeospatialSnapshot(
  organizationId: string | null | undefined,
): Promise<GeospatialSnapshot> {
  const org = typeof organizationId === "string" ? organizationId.trim() : "";
  if (!org) {
    return {
      state: "missing",
      gate: DISABLED_GEOSPATIAL_GATE,
      message: "Organization context is required to load site geospatial metadata.",
    };
  }

  const endpoint = process.env.STATION_GRAPHQL_URL;
  if (!endpoint) {
    return {
      state: "unavailable",
      gate: DISABLED_GEOSPATIAL_GATE,
      message: "Station API is not configured.",
    };
  }

  try {
    const response = await fetch(endpoint, {
      method: "POST",
      headers: {
        "Content-Type": "application/json",
        ...(await getAuthHeaders()),
      },
      body: JSON.stringify({
        query: GEOSPATIAL_QUERY,
        variables: { organizationId: org },
      }),
      cache: "no-store",
      redirect: "error",
      signal: AbortSignal.timeout(5000),
    });

    if (!response.ok) {
      return {
        state: "unavailable",
        gate: DISABLED_GEOSPATIAL_GATE,
        message: `Station API returned HTTP ${response.status}.`,
      };
    }

    const payload = (await response.json()) as {
      data?: {
        driverShellStatus?: { licensedMapTiles?: unknown };
        sites?: unknown[];
      };
      errors?: Array<{ message?: string }>;
    };

    if (Array.isArray(payload.errors) && payload.errors.length > 0) {
      return {
        state: "unavailable",
        gate: DISABLED_GEOSPATIAL_GATE,
        message: "Site geospatial data could not be loaded.",
      };
    }

    const shell = payload.data?.driverShellStatus;
    const licensedMapTiles =
      shell && typeof shell.licensedMapTiles === "boolean"
        ? shell.licensedMapTiles
        : false;
    const gate: GeospatialGateLike = {
      mapProviderMode: "DISABLED",
      licensedMapTiles,
      commercialActivationWired: false,
    };
    // Force fail-closed interpretation for stored gate echo
    const interpreted = interpretGeospatialGate(gate);

    const rawSites = Array.isArray(payload.data?.sites) ? payload.data?.sites : [];
    const sites: SiteGeospatialRecord[] = [];
    for (const raw of rawSites ?? []) {
      const parsed = parseSiteGeospatial(raw);
      if (parsed) {
        sites.push(parsed);
      }
    }

    return {
      state: "live",
      gate: {
        mapProviderMode: interpreted.mapProviderMode,
        licensedMapTiles: interpreted.licensedMapTiles,
        commercialActivationWired: interpreted.commercialActivationWired,
      },
      sites,
    };
  } catch {
    return {
      state: "unavailable",
      gate: DISABLED_GEOSPATIAL_GATE,
      message: "Site geospatial data could not be loaded.",
    };
  }
}
