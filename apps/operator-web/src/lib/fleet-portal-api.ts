import { getAuthHeaders } from "./auth";

export type FleetPortalStatus = {
  financeViewMode: string;
  financeViewsEnabled: boolean;
  readinessClaimAllowed: boolean;
};

export type FleetRecord = {
  id: string;
  organizationId: string;
  name: string;
  status: string;
  createdAt: string;
  updatedAt: string;
};

export type FleetPortalSnapshot =
  | {
      state: "live";
      portalStatus: FleetPortalStatus;
      fleets: FleetRecord[];
    }
  | {
      state: "unavailable";
      message: string;
    };

const FLEET_PORTAL_QUERY = `
  query OperatorFleetPortal($organizationId: ID!) {
    fleetPortalStatus(organizationId: $organizationId) {
      financeViewMode
      financeViewsEnabled
      readinessClaimAllowed
    }
    fleets(organizationId: $organizationId) {
      id
      organizationId
      name
      status
      createdAt
      updatedAt
    }
  }
`;

export function parseFleetPortalStatus(value: unknown): FleetPortalStatus | null {
  if (value === null || typeof value !== "object" || Array.isArray(value)) {
    return null;
  }
  const node = value as Record<string, unknown>;
  if (
    typeof node.financeViewMode !== "string" ||
    typeof node.financeViewsEnabled !== "boolean" ||
    typeof node.readinessClaimAllowed !== "boolean"
  ) {
    return null;
  }
  return {
    financeViewMode: node.financeViewMode,
    financeViewsEnabled: node.financeViewsEnabled,
    readinessClaimAllowed: node.readinessClaimAllowed,
  };
}

export function parseFleetRecord(value: unknown): FleetRecord | null {
  if (value === null || typeof value !== "object" || Array.isArray(value)) {
    return null;
  }
  const node = value as Record<string, unknown>;
  if (
    typeof node.id !== "string" ||
    typeof node.organizationId !== "string" ||
    typeof node.name !== "string" ||
    typeof node.status !== "string" ||
    typeof node.createdAt !== "string" ||
    typeof node.updatedAt !== "string"
  ) {
    return null;
  }
  return {
    id: node.id,
    organizationId: node.organizationId,
    name: node.name,
    status: node.status,
    createdAt: node.createdAt,
    updatedAt: node.updatedAt,
  };
}

/**
 * Loads FLT-01 fleet portal status + fleet list from Station Service.
 * Missing organization or malformed payloads stay unavailable.
 */
export async function getFleetPortalSnapshot(
  organizationId: string | null | undefined,
): Promise<FleetPortalSnapshot> {
  const endpoint = process.env.STATION_GRAPHQL_URL;
  if (!endpoint) {
    return {
      state: "unavailable",
      message: "Station API is not configured.",
    };
  }
  if (!organizationId) {
    return {
      state: "unavailable",
      message: "Active organization is required to load fleets.",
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
        query: FLEET_PORTAL_QUERY,
        variables: { organizationId },
      }),
      cache: "no-store",
      redirect: "error",
      signal: AbortSignal.timeout(5000),
    });

    if (!response.ok) {
      return {
        state: "unavailable",
        message: "Fleet portal data could not be loaded. Try again shortly.",
      };
    }

    const payload = (await response.json()) as {
      data?: {
        fleetPortalStatus?: unknown;
        fleets?: unknown;
      };
      errors?: Array<{ message?: string }>;
    };

    if (Array.isArray(payload.errors) && payload.errors.length > 0) {
      return {
        state: "unavailable",
        message: "Fleet portal data could not be loaded. Try again shortly.",
      };
    }

    const portalStatus = parseFleetPortalStatus(payload.data?.fleetPortalStatus);
    if (!portalStatus || !Array.isArray(payload.data?.fleets)) {
      return {
        state: "unavailable",
        message: "Fleet portal data could not be loaded. Try again shortly.",
      };
    }

    const fleets: FleetRecord[] = [];
    for (const raw of payload.data.fleets) {
      const parsed = parseFleetRecord(raw);
      if (!parsed) {
        return {
          state: "unavailable",
          message: "Fleet portal data could not be loaded. Try again shortly.",
        };
      }
      fleets.push(parsed);
    }

    return { state: "live", portalStatus, fleets };
  } catch {
    return {
      state: "unavailable",
      message: "Fleet portal data could not be loaded. Try again shortly.",
    };
  }
}
