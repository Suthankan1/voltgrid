import { getAuthHeaders } from "./auth";
import type { V2gStatusLike } from "./v2g-policy";

export type V2gEnrollment = {
  id: string;
  organizationId: string;
  siteId: string;
  stationId: string;
  evseId: number;
  vehicleId: string;
  utilityProgramId: string;
  vehicleCompatible: boolean;
  evseCompatible: boolean;
  protocolSupportsBidirectional: boolean;
  driverOptIn: boolean;
  exportLimitWatts: number;
  plannedExportWatts: number;
  status: string;
  gridExportAuthorized: boolean;
  rationale: string;
  version: number;
  createdAt: string;
  updatedAt: string;
};

export type V2gSnapshot =
  | {
      state: "live";
      status: V2gStatusLike;
      siteId: string | null;
      enrollments: V2gEnrollment[];
    }
  | {
      state: "unavailable";
      message: string;
    };

const V2G_STATUS_QUERY = `
  query OperatorV2gStatus($organizationId: ID!) {
    v2gStatus(organizationId: $organizationId) {
      activationMode
      gridExportAllowed
      bidirectionalDispatchAllowed
      optInRecordingAllowed
    }
  }
`;

const V2G_SITE_QUERY = `
  query OperatorV2gSite($organizationId: ID!, $siteId: ID!) {
    v2gStatus(organizationId: $organizationId) {
      activationMode
      gridExportAllowed
      bidirectionalDispatchAllowed
      optInRecordingAllowed
    }
    v2gProgramEnrollmentsBySite(organizationId: $organizationId, siteId: $siteId) {
      id
      organizationId
      siteId
      stationId
      evseId
      vehicleId
      utilityProgramId
      vehicleCompatible
      evseCompatible
      protocolSupportsBidirectional
      driverOptIn
      exportLimitWatts
      plannedExportWatts
      status
      gridExportAuthorized
      rationale
      version
      createdAt
      updatedAt
    }
  }
`;

export function parseV2gStatus(value: unknown): V2gStatusLike | null {
  if (value === null || typeof value !== "object" || Array.isArray(value)) {
    return null;
  }
  const node = value as Record<string, unknown>;
  if (
    typeof node.activationMode !== "string" ||
    typeof node.gridExportAllowed !== "boolean" ||
    typeof node.bidirectionalDispatchAllowed !== "boolean" ||
    typeof node.optInRecordingAllowed !== "boolean"
  ) {
    return null;
  }
  return {
    activationMode: node.activationMode,
    gridExportAllowed: node.gridExportAllowed,
    bidirectionalDispatchAllowed: node.bidirectionalDispatchAllowed,
    optInRecordingAllowed: node.optInRecordingAllowed,
  };
}

export function parseV2gEnrollment(value: unknown): V2gEnrollment | null {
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
    typeof node.vehicleId !== "string" ||
    typeof node.utilityProgramId !== "string" ||
    typeof node.vehicleCompatible !== "boolean" ||
    typeof node.evseCompatible !== "boolean" ||
    typeof node.protocolSupportsBidirectional !== "boolean" ||
    typeof node.driverOptIn !== "boolean" ||
    typeof node.exportLimitWatts !== "number" ||
    typeof node.plannedExportWatts !== "number" ||
    typeof node.status !== "string" ||
    typeof node.gridExportAuthorized !== "boolean" ||
    typeof node.rationale !== "string" ||
    typeof node.version !== "number" ||
    typeof node.createdAt !== "string" ||
    typeof node.updatedAt !== "string"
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
    utilityProgramId: node.utilityProgramId,
    vehicleCompatible: node.vehicleCompatible,
    evseCompatible: node.evseCompatible,
    protocolSupportsBidirectional: node.protocolSupportsBidirectional,
    driverOptIn: node.driverOptIn,
    exportLimitWatts: node.exportLimitWatts,
    plannedExportWatts: node.plannedExportWatts,
    status: node.status,
    gridExportAuthorized: node.gridExportAuthorized,
    rationale: node.rationale,
    version: node.version,
    createdAt: node.createdAt,
    updatedAt: node.updatedAt,
  };
}

/**
 * Loads ENR-04 V2G status + optional site enrollments.
 * Missing organization/site or malformed payloads stay unavailable.
 */
export async function getV2gSnapshot(input: {
  organizationId: string | null | undefined;
  siteId?: string | null;
}): Promise<V2gSnapshot> {
  const endpoint = process.env.STATION_GRAPHQL_URL;
  if (!endpoint) {
    return { state: "unavailable", message: "Station API is not configured." };
  }
  if (!input.organizationId) {
    return {
      state: "unavailable",
      message: "Active organization is required to load V2G enrollments.",
    };
  }

  const siteId = input.siteId?.trim() || "";
  const includeEnrollments = siteId.length > 0;

  try {
    const response = await fetch(endpoint, {
      method: "POST",
      headers: {
        "Content-Type": "application/json",
        ...(await getAuthHeaders()),
      },
      body: JSON.stringify({
        query: includeEnrollments ? V2G_SITE_QUERY : V2G_STATUS_QUERY,
        variables: includeEnrollments
          ? { organizationId: input.organizationId, siteId }
          : { organizationId: input.organizationId },
      }),
      cache: "no-store",
      signal: AbortSignal.timeout(5000),
    });

    if (!response.ok) {
      return {
        state: "unavailable",
        message: "V2G data could not be loaded. Try again shortly.",
      };
    }

    const payload = (await response.json()) as {
      data?: {
        v2gStatus?: unknown;
        v2gProgramEnrollmentsBySite?: unknown;
      };
      errors?: Array<{ message?: string }>;
    };

    if (Array.isArray(payload.errors) && payload.errors.length > 0) {
      return {
        state: "unavailable",
        message:
          payload.errors[0]?.message ??
          "V2G data could not be loaded. Try again shortly.",
      };
    }

    const status = parseV2gStatus(payload.data?.v2gStatus);
    if (!status) {
      return {
        state: "unavailable",
        message: "Invalid v2gStatus payload.",
      };
    }

    if (!includeEnrollments) {
      return { state: "live", status, siteId: null, enrollments: [] };
    }

    const raw = payload.data?.v2gProgramEnrollmentsBySite;
    if (!Array.isArray(raw)) {
      return {
        state: "unavailable",
        message: "Invalid v2gProgramEnrollmentsBySite payload.",
      };
    }

    const enrollments: V2gEnrollment[] = [];
    for (const row of raw) {
      const parsed = parseV2gEnrollment(row);
      if (!parsed) {
        return {
          state: "unavailable",
          message: "Invalid V2G enrollment payload.",
        };
      }
      enrollments.push(parsed);
    }

    return { state: "live", status, siteId, enrollments };
  } catch {
    return {
      state: "unavailable",
      message: "V2G data could not be loaded. Try again shortly.",
    };
  }
}
