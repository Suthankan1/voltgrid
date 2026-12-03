import { getAuthHeaders } from "./auth";
import type { HostPortalStatusLike } from "./host-portal-policy";

export type HostSiteOperationalSnapshot = {
  organizationId: string;
  siteId: string;
  siteName: string;
  stationCount: number;
  onlineStationCount: number;
  freshness: string;
  observedAt: string | null;
  note: string | null;
  uptimeClaimAllowed: boolean;
};

export type HostPortalSnapshot =
  | {
      state: "live";
      status: HostPortalStatusLike;
      sites: HostSiteOperationalSnapshot[];
    }
  | {
      state: "unavailable";
      message: string;
    };

const HOST_PORTAL_QUERY = `
  query OperatorHostPortal($organizationId: ID!) {
    hostPortalStatus(organizationId: $organizationId) {
      pilotMode
      financeViewMode
      uptimeClaimAllowed
      financeViewsEnabled
    }
    hostOwnedSites(organizationId: $organizationId) {
      organizationId
      siteId
      siteName
      stationCount
      onlineStationCount
      freshness
      observedAt
      note
      uptimeClaimAllowed
    }
  }
`;

export function parseHostPortalStatus(value: unknown): HostPortalStatusLike | null {
  if (value === null || typeof value !== "object" || Array.isArray(value)) {
    return null;
  }
  const node = value as Record<string, unknown>;
  if (
    typeof node.pilotMode !== "string" ||
    typeof node.financeViewMode !== "string" ||
    typeof node.uptimeClaimAllowed !== "boolean" ||
    typeof node.financeViewsEnabled !== "boolean"
  ) {
    return null;
  }
  return {
    pilotMode: node.pilotMode,
    financeViewMode: node.financeViewMode,
    uptimeClaimAllowed: node.uptimeClaimAllowed,
    financeViewsEnabled: node.financeViewsEnabled,
  };
}

export function parseHostSiteOperationalSnapshot(
  value: unknown,
): HostSiteOperationalSnapshot | null {
  if (value === null || typeof value !== "object" || Array.isArray(value)) {
    return null;
  }
  const node = value as Record<string, unknown>;
  if (
    typeof node.organizationId !== "string" ||
    typeof node.siteId !== "string" ||
    typeof node.siteName !== "string" ||
    typeof node.stationCount !== "number" ||
    typeof node.onlineStationCount !== "number" ||
    typeof node.freshness !== "string" ||
    typeof node.uptimeClaimAllowed !== "boolean" ||
    !(node.observedAt === null || typeof node.observedAt === "string") ||
    !(node.note === null || typeof node.note === "string" || node.note === undefined)
  ) {
    return null;
  }
  return {
    organizationId: node.organizationId,
    siteId: node.siteId,
    siteName: node.siteName,
    stationCount: node.stationCount,
    onlineStationCount: node.onlineStationCount,
    freshness: node.freshness,
    observedAt: node.observedAt ?? null,
    note: node.note ?? null,
    uptimeClaimAllowed: node.uptimeClaimAllowed,
  };
}

/**
 * Loads HOST-01 portal status + assignment-scoped owned sites.
 * Missing organization or malformed payloads stay unavailable.
 */
export async function getHostPortalSnapshot(
  organizationId: string | null | undefined,
): Promise<HostPortalSnapshot> {
  const endpoint = process.env.STATION_GRAPHQL_URL;
  if (!endpoint) {
    return { state: "unavailable", message: "Station API is not configured." };
  }
  if (!organizationId) {
    return {
      state: "unavailable",
      message: "Active organization is required to load host-owned sites.",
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
        query: HOST_PORTAL_QUERY,
        variables: { organizationId },
      }),
      cache: "no-store",
      redirect: "error",
      signal: AbortSignal.timeout(5000),
    });

    if (!response.ok) {
      return {
        state: "unavailable",
        message: "Host portal data could not be loaded. Try again shortly.",
      };
    }

    const payload = (await response.json()) as {
      data?: {
        hostPortalStatus?: unknown;
        hostOwnedSites?: unknown;
      };
      errors?: Array<{ message?: string }>;
    };

    if (Array.isArray(payload.errors) && payload.errors.length > 0) {
      return {
        state: "unavailable",
        message: "Host portal data could not be loaded. Try again shortly.",
      };
    }

    const status = parseHostPortalStatus(payload.data?.hostPortalStatus);
    if (!status) {
      return {
        state: "unavailable",
        message: "Host portal data could not be loaded. Try again shortly.",
      };
    }

    if (!Array.isArray(payload.data?.hostOwnedSites)) {
      return {
        state: "unavailable",
        message: "Host portal data could not be loaded. Try again shortly.",
      };
    }

    const sites: HostSiteOperationalSnapshot[] = [];
    for (const raw of payload.data.hostOwnedSites) {
      const parsed = parseHostSiteOperationalSnapshot(raw);
      if (!parsed) {
        return {
          state: "unavailable",
          message: "Host portal data could not be loaded. Try again shortly.",
        };
      }
      sites.push(parsed);
    }

    return { state: "live", status, sites };
  } catch {
    return {
      state: "unavailable",
      message: "Host portal data could not be loaded. Try again shortly.",
    };
  }
}
