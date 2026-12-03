import { getAuthHeaders } from "./auth";
import type { SolarBessStatusLike } from "./solar-bess-policy";

export type SolarBessPlan = {
  id: string;
  organizationId: string;
  siteId: string;
  snapshotId: string;
  status: string;
  targetBatteryPowerWatts: number;
  expectedGridImportWatts: number;
  respectsBatteryBounds: boolean;
  respectsInverterLimits: boolean;
  respectsGridImportCap: boolean;
  liveDispatchAuthorized: boolean;
  rationale: string;
  version: number;
  createdAt: string;
  updatedAt: string;
};

export type SolarBessSnapshot =
  | {
      state: "live";
      status: SolarBessStatusLike;
      siteId: string | null;
      plans: SolarBessPlan[];
    }
  | {
      state: "unavailable";
      message: string;
    };

const SOLAR_BESS_STATUS_QUERY = `
  query OperatorSolarBessStatus($organizationId: ID!) {
    solarBessStatus(organizationId: $organizationId) {
      dispatchMode
      liveInverterDispatchAllowed
      shadowPlanningAllowed
      safeFallbackPreferredOnStaleTelemetry
    }
  }
`;

const SOLAR_BESS_SITE_QUERY = `
  query OperatorSolarBessSite($organizationId: ID!, $siteId: ID!) {
    solarBessStatus(organizationId: $organizationId) {
      dispatchMode
      liveInverterDispatchAllowed
      shadowPlanningAllowed
      safeFallbackPreferredOnStaleTelemetry
    }
    solarBessActivePlans(organizationId: $organizationId, siteId: $siteId) {
      id
      organizationId
      siteId
      snapshotId
      status
      targetBatteryPowerWatts
      expectedGridImportWatts
      respectsBatteryBounds
      respectsInverterLimits
      respectsGridImportCap
      liveDispatchAuthorized
      rationale
      version
      createdAt
      updatedAt
    }
  }
`;

export function parseSolarBessStatus(value: unknown): SolarBessStatusLike | null {
  if (value === null || typeof value !== "object" || Array.isArray(value)) return null;
  const node = value as Record<string, unknown>;
  if (
    typeof node.dispatchMode !== "string" ||
    typeof node.liveInverterDispatchAllowed !== "boolean" ||
    typeof node.shadowPlanningAllowed !== "boolean" ||
    typeof node.safeFallbackPreferredOnStaleTelemetry !== "boolean"
  ) {
    return null;
  }
  return {
    dispatchMode: node.dispatchMode,
    liveInverterDispatchAllowed: node.liveInverterDispatchAllowed,
    shadowPlanningAllowed: node.shadowPlanningAllowed,
    safeFallbackPreferredOnStaleTelemetry: node.safeFallbackPreferredOnStaleTelemetry,
  };
}

export function parseSolarBessPlan(value: unknown): SolarBessPlan | null {
  if (value === null || typeof value !== "object" || Array.isArray(value)) return null;
  const node = value as Record<string, unknown>;
  if (
    typeof node.id !== "string" ||
    typeof node.organizationId !== "string" ||
    typeof node.siteId !== "string" ||
    typeof node.snapshotId !== "string" ||
    typeof node.status !== "string" ||
    typeof node.targetBatteryPowerWatts !== "number" ||
    !Number.isFinite(node.targetBatteryPowerWatts) ||
    typeof node.expectedGridImportWatts !== "number" ||
    !Number.isFinite(node.expectedGridImportWatts) ||
    typeof node.respectsBatteryBounds !== "boolean" ||
    typeof node.respectsInverterLimits !== "boolean" ||
    typeof node.respectsGridImportCap !== "boolean" ||
    typeof node.liveDispatchAuthorized !== "boolean" ||
    typeof node.rationale !== "string" ||
    typeof node.version !== "number" ||
    !Number.isFinite(node.version) ||
    typeof node.createdAt !== "string" ||
    typeof node.updatedAt !== "string"
  ) {
    return null;
  }
  return {
    id: node.id,
    organizationId: node.organizationId,
    siteId: node.siteId,
    snapshotId: node.snapshotId,
    status: node.status,
    targetBatteryPowerWatts: node.targetBatteryPowerWatts,
    expectedGridImportWatts: node.expectedGridImportWatts,
    respectsBatteryBounds: node.respectsBatteryBounds,
    respectsInverterLimits: node.respectsInverterLimits,
    respectsGridImportCap: node.respectsGridImportCap,
    liveDispatchAuthorized: node.liveDispatchAuthorized,
    rationale: node.rationale,
    version: node.version,
    createdAt: node.createdAt,
    updatedAt: node.updatedAt,
  };
}

/**
 * Loads ENR-03 solar/BESS status + optional site shadow plans.
 */
export async function getSolarBessSnapshot(input: {
  organizationId: string | null | undefined;
  siteId?: string | null;
}): Promise<SolarBessSnapshot> {
  const endpoint = process.env.STATION_GRAPHQL_URL;
  if (!endpoint) {
    return { state: "unavailable", message: "Station API is not configured." };
  }
  if (!input.organizationId) {
    return {
      state: "unavailable",
      message: "Active organization is required to load solar/BESS plans.",
    };
  }

  const siteId = input.siteId?.trim() || "";
  const includeSite = siteId.length > 0;

  try {
    const response = await fetch(endpoint, {
      method: "POST",
      headers: {
        "Content-Type": "application/json",
        ...(await getAuthHeaders()),
      },
      body: JSON.stringify({
        query: includeSite ? SOLAR_BESS_SITE_QUERY : SOLAR_BESS_STATUS_QUERY,
        variables: includeSite
          ? { organizationId: input.organizationId, siteId }
          : { organizationId: input.organizationId },
      }),
      cache: "no-store",
      redirect: "error",
      signal: AbortSignal.timeout(5000),
    });

    if (!response.ok) {
      return {
        state: "unavailable",
        message: "Solar/BESS data could not be loaded. Try again shortly.",
      };
    }

    const payload = (await response.json()) as {
      data?: {
        solarBessStatus?: unknown;
        solarBessActivePlans?: unknown;
      };
      errors?: Array<{ message?: string }>;
    };

    if (Array.isArray(payload.errors) && payload.errors.length > 0) {
      return {
        state: "unavailable",
        message: "Solar/BESS data could not be loaded. Try again shortly.",
      };
    }

    const status = parseSolarBessStatus(payload.data?.solarBessStatus);
    if (!status) {
      return {
        state: "unavailable",
        message: "Solar/BESS data could not be loaded. Try again shortly.",
      };
    }

    if (!includeSite) {
      return { state: "live", status, siteId: null, plans: [] };
    }

    if (!Array.isArray(payload.data?.solarBessActivePlans)) {
      return {
        state: "unavailable",
        message: "Solar/BESS data could not be loaded. Try again shortly.",
      };
    }

    const plans: SolarBessPlan[] = [];
    for (const raw of payload.data.solarBessActivePlans) {
      const parsed = parseSolarBessPlan(raw);
      if (!parsed) {
        return {
          state: "unavailable",
          message: "Solar/BESS data could not be loaded. Try again shortly.",
        };
      }
      plans.push(parsed);
    }

    return { state: "live", status, siteId, plans };
  } catch {
    return {
      state: "unavailable",
      message: "Solar/BESS data could not be loaded. Try again shortly.",
    };
  }
}
