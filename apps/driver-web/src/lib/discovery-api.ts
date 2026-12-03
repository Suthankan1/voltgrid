import {
  interpretDiscoveredSitePage,
  type DiscoveredSiteLike,
  type DiscoveredSitePageLike,
} from "./discovery-list-policy";

export type DiscoveryViewport = {
  southLat: number;
  westLng: number;
  northLat: number;
  eastLng: number;
};

export type DiscoverSitesSnapshot =
  | {
      state: "live";
      page: number;
      size: number;
      totalElements: number;
      totalPages: number;
      hasNext: boolean;
      mapProviderMode: string;
      sites: DiscoveredSiteLike[];
      interpretation: ReturnType<typeof interpretDiscoveredSitePage>;
      viewport: DiscoveryViewport;
    }
  | {
      state: "unavailable";
      message: string;
      interpretation: ReturnType<typeof interpretDiscoveredSitePage>;
    };

const DISCOVER_SITES_QUERY = `
  query DriverDiscoverSites($input: DiscoverSitesInput!) {
    discoverSites(input: $input) {
      content {
        siteId
        organizationId
        name
        latitude
        longitude
        accessibilityStatus
        availability
        listAccessible
        mapProviderMode
        connectors {
          stationId
          evseId
          connectorId
          status
          freshness
          powerType
          connectorStandard
          ratedPowerKw
        }
      }
      page
      size
      totalElements
      totalPages
      hasNext
      mapProviderMode
    }
  }
`;

/** Session-derived headers only — never STATION_GRAPHQL_AUTHORIZATION (AUD-NEW-002). */
function resolveAuthHeaders(explicit?: Record<string, string> | null): Record<string, string> {
  if (!explicit || Object.keys(explicit).length === 0) return {};
  return { ...explicit };
}

function readNumberEnv(name: string): number | null {
  const raw =
    typeof process !== "undefined" && process.env?.[name]
      ? process.env[name]!.trim()
      : "";
  if (!raw) return null;
  const value = Number(raw);
  return Number.isFinite(value) ? value : null;
}

/**
 * Query viewport for list discovery. Env overrides preferred; otherwise a
 * documented default Colombo-metro bbox used only as GraphQL input (not a
 * claimed site coordinate invention in the UI).
 */
export function resolveDiscoveryViewport(): DiscoveryViewport {
  const southLat = readNumberEnv("DRIVER_DISCOVERY_SOUTH_LAT");
  const westLng = readNumberEnv("DRIVER_DISCOVERY_WEST_LNG");
  const northLat = readNumberEnv("DRIVER_DISCOVERY_NORTH_LAT");
  const eastLng = readNumberEnv("DRIVER_DISCOVERY_EAST_LNG");
  if (
    southLat !== null &&
    westLng !== null &&
    northLat !== null &&
    eastLng !== null
  ) {
    return { southLat, westLng, northLat, eastLng };
  }
  return {
    southLat: 6.82,
    westLng: 79.78,
    northLat: 6.98,
    eastLng: 79.95,
  };
}

function parseSite(value: unknown): DiscoveredSiteLike | null {
  if (value === null || typeof value !== "object" || Array.isArray(value)) {
    return null;
  }
  const node = value as Record<string, unknown>;
  if (
    typeof node.siteId !== "string" ||
    typeof node.name !== "string" ||
    typeof node.latitude !== "number" ||
    typeof node.longitude !== "number" ||
    typeof node.accessibilityStatus !== "string" ||
    typeof node.availability !== "string" ||
    typeof node.listAccessible !== "boolean" ||
    typeof node.mapProviderMode !== "string" ||
    !Array.isArray(node.connectors)
  ) {
    return null;
  }
  if (
    node.organizationId !== undefined &&
    node.organizationId !== null &&
    typeof node.organizationId !== "string"
  ) {
    return null;
  }

  const connectors = [];
  for (const raw of node.connectors) {
    if (raw === null || typeof raw !== "object" || Array.isArray(raw)) {
      return null;
    }
    const c = raw as Record<string, unknown>;
    if (
      typeof c.stationId !== "string" ||
      typeof c.evseId !== "number" ||
      typeof c.connectorId !== "number" ||
      typeof c.status !== "string" ||
      typeof c.freshness !== "string"
    ) {
      return null;
    }
    connectors.push({
      stationId: c.stationId,
      evseId: c.evseId,
      connectorId: c.connectorId,
      status: c.status,
      statusFreshness: c.freshness,
      powerType: typeof c.powerType === "string" ? c.powerType : null,
      connectorStandard:
        typeof c.connectorStandard === "string" ? c.connectorStandard : null,
      ratedPowerKw: typeof c.ratedPowerKw === "number" ? c.ratedPowerKw : null,
    });
  }

  return {
    siteId: node.siteId,
    organizationId: typeof node.organizationId === "string" ? node.organizationId : null,
    name: node.name,
    latitude: node.latitude,
    longitude: node.longitude,
    accessibilityStatus: node.accessibilityStatus,
    availability: node.availability,
    listAccessible: node.listAccessible,
    mapProviderMode: node.mapProviderMode,
    connectors,
  };
}

/**
 * DRV-02 discoverSites fetch. Map tiles stay DISABLED; STALE/UNKNOWN never
 * count as definitive free via interpretDiscoveredSitePage.
 */
export async function getDiscoverSites(input?: {
  organizationId?: string | null;
  viewport?: DiscoveryViewport;
  page?: number;
  size?: number;
  requireDefinitiveAvailability?: boolean;
  authHeaders?: Record<string, string>;
}): Promise<DiscoverSitesSnapshot> {
  const organizationId =
    typeof input?.organizationId === "string" ? input.organizationId.trim() : "";
  if (!organizationId) {
    return {
      state: "unavailable",
      message: "Organization context is required to discover sites.",
      interpretation: interpretDiscoveredSitePage(null),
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
      interpretation: interpretDiscoveredSitePage(null),
    };
  }

  const viewport = input?.viewport ?? resolveDiscoveryViewport();

  try {
    const response = await fetch(endpoint, {
      method: "POST",
      headers: {
        "Content-Type": "application/json",
        ...resolveAuthHeaders(input?.authHeaders),
      },
      body: JSON.stringify({
        query: DISCOVER_SITES_QUERY,
        variables: {
          input: {
            organizationId,
            southLat: viewport.southLat,
            westLng: viewport.westLng,
            northLat: viewport.northLat,
            eastLng: viewport.eastLng,
            requireDefinitiveAvailability: input?.requireDefinitiveAvailability ?? false,
            page: input?.page ?? 0,
            size: input?.size ?? 20,
          },
        },
      }),
      cache: "no-store",
      redirect: "error",
      signal: AbortSignal.timeout(5000),
    });

    if (!response.ok) {
      return {
        state: "unavailable",
        message: `Station API returned HTTP ${response.status}.`,
        interpretation: interpretDiscoveredSitePage(null),
      };
    }

    const payload = (await response.json()) as {
      data?: { discoverSites?: unknown };
      errors?: Array<{ message?: string }>;
    };

    if (payload.errors?.length || !payload.data?.discoverSites) {
      return {
        state: "unavailable",
        message: "Discovery list could not be loaded.",
        interpretation: interpretDiscoveredSitePage(null),
      };
    }

    const pageNode = payload.data.discoverSites as Record<string, unknown>;
    if (
      !Array.isArray(pageNode.content) ||
      typeof pageNode.page !== "number" ||
      typeof pageNode.size !== "number" ||
      typeof pageNode.totalElements !== "number" ||
      typeof pageNode.totalPages !== "number" ||
      typeof pageNode.hasNext !== "boolean" ||
      typeof pageNode.mapProviderMode !== "string"
    ) {
      return {
        state: "unavailable",
        message: "Discovery list could not be loaded.",
        interpretation: interpretDiscoveredSitePage(null),
      };
    }

    const sites: DiscoveredSiteLike[] = [];
    for (const raw of pageNode.content) {
      const parsed = parseSite(raw);
      if (!parsed) {
        return {
          state: "unavailable",
          message: "Discovery list could not be loaded.",
          interpretation: interpretDiscoveredSitePage(null),
        };
      }
      sites.push(parsed);
    }

    const pageLike: DiscoveredSitePageLike = {
      content: sites,
      page: pageNode.page,
      size: pageNode.size,
      totalElements: pageNode.totalElements,
      hasNext: pageNode.hasNext,
      mapProviderMode: pageNode.mapProviderMode,
    };

    return {
      state: "live",
      page: pageNode.page,
      size: pageNode.size,
      totalElements: pageNode.totalElements,
      totalPages: pageNode.totalPages,
      hasNext: pageNode.hasNext,
      mapProviderMode: pageNode.mapProviderMode,
      sites,
      interpretation: interpretDiscoveredSitePage(pageLike),
      viewport,
    };
  } catch {
    return {
      state: "unavailable",
      message: "Station API could not be reached for discovery.",
      interpretation: interpretDiscoveredSitePage(null),
    };
  }
}
