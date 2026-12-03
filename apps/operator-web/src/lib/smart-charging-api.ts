import { getAuthHeaders } from "./auth";
import type { SmartChargingStatusLike } from "./smart-charging-policy";

export type SmartChargingSchedule = {
  id: string;
  organizationId: string;
  siteId: string;
  stationId: string;
  evseId: number;
  vehicleId: string | null;
  departureAt: string;
  energyNeedWh: number;
  siteLimitAmps: number;
  plannedAmps: number;
  status: string;
  feasibilityNote: string;
  readinessGuaranteed: boolean;
  version: number;
  createdAt: string;
  updatedAt: string;
};

export type SmartChargingSnapshot =
  | {
      state: "live";
      status: SmartChargingStatusLike;
      schedules: SmartChargingSchedule[];
      siteId: string | null;
    }
  | {
      state: "unavailable";
      message: string;
    };

const SMART_CHARGING_STATUS_QUERY = `
  query OperatorSmartChargingStatus($organizationId: ID!) {
    smartChargingStatus(organizationId: $organizationId) {
      dispatchMode
      liveProfileDispatchAllowed
      schedulePlanningAllowed
      readinessGuaranteeAllowed
    }
  }
`;

const SMART_CHARGING_SCHEDULES_QUERY = `
  query OperatorSmartChargingSchedules($organizationId: ID!, $siteId: ID!) {
    smartChargingStatus(organizationId: $organizationId) {
      dispatchMode
      liveProfileDispatchAllowed
      schedulePlanningAllowed
      readinessGuaranteeAllowed
    }
    smartChargingSchedulesBySite(organizationId: $organizationId, siteId: $siteId) {
      id
      organizationId
      siteId
      stationId
      evseId
      vehicleId
      departureAt
      energyNeedWh
      siteLimitAmps
      plannedAmps
      status
      feasibilityNote
      readinessGuaranteed
      version
      createdAt
      updatedAt
    }
  }
`;

export function parseSmartChargingStatus(
  value: unknown,
): SmartChargingStatusLike | null {
  if (value === null || typeof value !== "object" || Array.isArray(value)) {
    return null;
  }
  const node = value as Record<string, unknown>;
  if (
    typeof node.dispatchMode !== "string" ||
    typeof node.liveProfileDispatchAllowed !== "boolean" ||
    typeof node.schedulePlanningAllowed !== "boolean" ||
    typeof node.readinessGuaranteeAllowed !== "boolean"
  ) {
    return null;
  }
  return {
    dispatchMode: node.dispatchMode,
    liveProfileDispatchAllowed: node.liveProfileDispatchAllowed,
    schedulePlanningAllowed: node.schedulePlanningAllowed,
    readinessGuaranteeAllowed: node.readinessGuaranteeAllowed,
  };
}

export function parseSmartChargingSchedule(
  value: unknown,
): SmartChargingSchedule | null {
  if (value === null || typeof value !== "object" || Array.isArray(value)) {
    return null;
  }
  const node = value as Record<string, unknown>;
  if (
    typeof node.id !== "string" ||
    typeof node.organizationId !== "string" ||
    typeof node.siteId !== "string" ||
    typeof node.stationId !== "string" ||
    typeof node.evseId !== "number" ||
    typeof node.departureAt !== "string" ||
    typeof node.energyNeedWh !== "number" ||
    typeof node.siteLimitAmps !== "number" ||
    typeof node.plannedAmps !== "number" ||
    typeof node.status !== "string" ||
    typeof node.feasibilityNote !== "string" ||
    typeof node.readinessGuaranteed !== "boolean" ||
    typeof node.version !== "number" ||
    typeof node.createdAt !== "string" ||
    typeof node.updatedAt !== "string" ||
    !(node.vehicleId === null || typeof node.vehicleId === "string")
  ) {
    return null;
  }
  return {
    id: node.id,
    organizationId: node.organizationId,
    siteId: node.siteId,
    stationId: node.stationId,
    evseId: node.evseId,
    vehicleId: node.vehicleId,
    departureAt: node.departureAt,
    energyNeedWh: node.energyNeedWh,
    siteLimitAmps: node.siteLimitAmps,
    plannedAmps: node.plannedAmps,
    status: node.status,
    feasibilityNote: node.feasibilityNote,
    readinessGuaranteed: node.readinessGuaranteed,
    version: node.version,
    createdAt: node.createdAt,
    updatedAt: node.updatedAt,
  };
}

/**
 * Loads ENR-02 smart charging status + optional site schedules.
 * Missing organization/site or malformed payloads stay unavailable.
 */
export async function getSmartChargingSnapshot(input: {
  organizationId: string | null | undefined;
  siteId?: string | null;
}): Promise<SmartChargingSnapshot> {
  const endpoint = process.env.STATION_GRAPHQL_URL;
  if (!endpoint) {
    return { state: "unavailable", message: "Station API is not configured." };
  }
  if (!input.organizationId) {
    return {
      state: "unavailable",
      message: "Active organization is required to load smart charging schedules.",
    };
  }

  const siteId = input.siteId?.trim() || "";
  const includeSchedules = siteId.length > 0;

  try {
    const response = await fetch(endpoint, {
      method: "POST",
      headers: {
        "Content-Type": "application/json",
        ...(await getAuthHeaders()),
      },
      body: JSON.stringify({
        query: includeSchedules
          ? SMART_CHARGING_SCHEDULES_QUERY
          : SMART_CHARGING_STATUS_QUERY,
        variables: includeSchedules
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
        message: "Smart charging data could not be loaded. Try again shortly.",
      };
    }

    const payload = (await response.json()) as {
      data?: {
        smartChargingStatus?: unknown;
        smartChargingSchedulesBySite?: unknown;
      };
      errors?: Array<{ message?: string }>;
    };

    if (Array.isArray(payload.errors) && payload.errors.length > 0) {
      return {
        state: "unavailable",
        message: "Smart charging data could not be loaded. Try again shortly.",
      };
    }

    const status = parseSmartChargingStatus(payload.data?.smartChargingStatus);
    if (!status) {
      return {
        state: "unavailable",
        message: "Smart charging data could not be loaded. Try again shortly.",
      };
    }

    if (!includeSchedules) {
      return { state: "live", status, schedules: [], siteId: null };
    }

    if (!Array.isArray(payload.data?.smartChargingSchedulesBySite)) {
      return {
        state: "unavailable",
        message: "Smart charging data could not be loaded. Try again shortly.",
      };
    }

    const schedules: SmartChargingSchedule[] = [];
    for (const raw of payload.data.smartChargingSchedulesBySite) {
      const parsed = parseSmartChargingSchedule(raw);
      if (!parsed) {
        return {
          state: "unavailable",
          message: "Smart charging data could not be loaded. Try again shortly.",
        };
      }
      schedules.push(parsed);
    }

    return { state: "live", status, schedules, siteId };
  } catch {
    return {
      state: "unavailable",
      message: "Smart charging data could not be loaded. Try again shortly.",
    };
  }
}
