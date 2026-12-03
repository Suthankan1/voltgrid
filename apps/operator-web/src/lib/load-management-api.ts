import { getAuthHeaders } from "./auth";
import type { LoadManagementStatusLike } from "./load-management-policy";

export type SiteImportLimit = {
  id: string;
  organizationId: string;
  siteId: string;
  version: number;
  limitAmps: number;
  phaseCount: number;
  source: string;
  approvedBy: string;
  effectiveFrom: string;
  effectiveTo: string | null;
  status: string;
  createdAt: string;
};

export type StaticLoadAllocation = {
  id: string;
  organizationId: string;
  siteId: string;
  importLimitId: string;
  stationId: string;
  evseId: number;
  allocatedAmps: number;
  createdAt: string;
};

export type LoadManagementSnapshot =
  | {
      state: "live";
      status: LoadManagementStatusLike;
      siteId: string | null;
      importLimit: SiteImportLimit | null;
      allocations: StaticLoadAllocation[];
      remainingAmps: number | null;
    }
  | {
      state: "unavailable";
      message: string;
    };

const LOAD_MANAGEMENT_STATUS_QUERY = `
  query OperatorLoadManagementStatus($organizationId: ID!) {
    loadManagementStatus(organizationId: $organizationId) {
      dynamicControlMode
      dynamicRemoteDispatchAllowed
      staticAllocationAllowed
    }
  }
`;

const LOAD_MANAGEMENT_SITE_QUERY = `
  query OperatorLoadManagementSite($organizationId: ID!, $siteId: ID!) {
    loadManagementStatus(organizationId: $organizationId) {
      dynamicControlMode
      dynamicRemoteDispatchAllowed
      staticAllocationAllowed
    }
    siteImportLimit(organizationId: $organizationId, siteId: $siteId) {
      id
      organizationId
      siteId
      version
      limitAmps
      phaseCount
      source
      approvedBy
      effectiveFrom
      effectiveTo
      status
      createdAt
    }
    siteStaticLoadAllocations(organizationId: $organizationId, siteId: $siteId) {
      id
      organizationId
      siteId
      importLimitId
      stationId
      evseId
      allocatedAmps
      createdAt
    }
    siteRemainingImportAmps(organizationId: $organizationId, siteId: $siteId)
  }
`;

export function parseLoadManagementStatus(
  value: unknown,
): LoadManagementStatusLike | null {
  if (value === null || typeof value !== "object" || Array.isArray(value)) {
    return null;
  }
  const node = value as Record<string, unknown>;
  if (
    typeof node.dynamicControlMode !== "string" ||
    typeof node.dynamicRemoteDispatchAllowed !== "boolean" ||
    typeof node.staticAllocationAllowed !== "boolean"
  ) {
    return null;
  }
  return {
    dynamicControlMode: node.dynamicControlMode,
    dynamicRemoteDispatchAllowed: node.dynamicRemoteDispatchAllowed,
    staticAllocationAllowed: node.staticAllocationAllowed,
  };
}

export function parseSiteImportLimit(value: unknown): SiteImportLimit | null {
  if (value === null || typeof value !== "object" || Array.isArray(value)) {
    return null;
  }
  const node = value as Record<string, unknown>;
  if (
    typeof node.id !== "string" ||
    typeof node.organizationId !== "string" ||
    typeof node.siteId !== "string" ||
    typeof node.version !== "number" ||
    !Number.isFinite(node.version) ||
    typeof node.limitAmps !== "number" ||
    !Number.isFinite(node.limitAmps) ||
    typeof node.phaseCount !== "number" ||
    !Number.isFinite(node.phaseCount) ||
    typeof node.source !== "string" ||
    typeof node.approvedBy !== "string" ||
    typeof node.effectiveFrom !== "string" ||
    !(node.effectiveTo === null || typeof node.effectiveTo === "string") ||
    typeof node.status !== "string" ||
    typeof node.createdAt !== "string"
  ) {
    return null;
  }
  return {
    id: node.id,
    organizationId: node.organizationId,
    siteId: node.siteId,
    version: node.version,
    limitAmps: node.limitAmps,
    phaseCount: node.phaseCount,
    source: node.source,
    approvedBy: node.approvedBy,
    effectiveFrom: node.effectiveFrom,
    effectiveTo: node.effectiveTo,
    status: node.status,
    createdAt: node.createdAt,
  };
}

export function parseStaticLoadAllocation(
  value: unknown,
): StaticLoadAllocation | null {
  if (value === null || typeof value !== "object" || Array.isArray(value)) {
    return null;
  }
  const node = value as Record<string, unknown>;
  if (
    typeof node.id !== "string" ||
    typeof node.organizationId !== "string" ||
    typeof node.siteId !== "string" ||
    typeof node.importLimitId !== "string" ||
    typeof node.stationId !== "string" ||
    typeof node.evseId !== "number" ||
    !Number.isFinite(node.evseId) ||
    typeof node.allocatedAmps !== "number" ||
    !Number.isFinite(node.allocatedAmps) ||
    typeof node.createdAt !== "string"
  ) {
    return null;
  }
  return {
    id: node.id,
    organizationId: node.organizationId,
    siteId: node.siteId,
    importLimitId: node.importLimitId,
    stationId: node.stationId,
    evseId: node.evseId,
    allocatedAmps: node.allocatedAmps,
    createdAt: node.createdAt,
  };
}

/**
 * Loads ENR-01 load management status + optional site import limit/allocations.
 */
export async function getLoadManagementSnapshot(input: {
  organizationId: string | null | undefined;
  siteId?: string | null;
}): Promise<LoadManagementSnapshot> {
  const endpoint = process.env.STATION_GRAPHQL_URL;
  if (!endpoint) {
    return { state: "unavailable", message: "Station API is not configured." };
  }
  if (!input.organizationId) {
    return {
      state: "unavailable",
      message: "Active organization is required to load load management.",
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
        query: includeSite
          ? LOAD_MANAGEMENT_SITE_QUERY
          : LOAD_MANAGEMENT_STATUS_QUERY,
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
        message: "Load management data could not be loaded. Try again shortly.",
      };
    }

    const payload = (await response.json()) as {
      data?: {
        loadManagementStatus?: unknown;
        siteImportLimit?: unknown;
        siteStaticLoadAllocations?: unknown;
        siteRemainingImportAmps?: unknown;
      };
      errors?: Array<{ message?: string }>;
    };

    if (Array.isArray(payload.errors) && payload.errors.length > 0) {
      return {
        state: "unavailable",
        message: "Load management data could not be loaded. Try again shortly.",
      };
    }

    const status = parseLoadManagementStatus(payload.data?.loadManagementStatus);
    if (!status) {
      return {
        state: "unavailable",
        message: "Load management data could not be loaded. Try again shortly.",
      };
    }

    if (!includeSite) {
      return {
        state: "live",
        status,
        siteId: null,
        importLimit: null,
        allocations: [],
        remainingAmps: null,
      };
    }

    const rawLimit = payload.data?.siteImportLimit;
    const importLimit =
      rawLimit === null || rawLimit === undefined
        ? null
        : parseSiteImportLimit(rawLimit);
    if (rawLimit !== null && rawLimit !== undefined && !importLimit) {
      return {
        state: "unavailable",
        message: "Load management data could not be loaded. Try again shortly.",
      };
    }

    if (!Array.isArray(payload.data?.siteStaticLoadAllocations)) {
      return {
        state: "unavailable",
        message: "Load management data could not be loaded. Try again shortly.",
      };
    }

    const allocations: StaticLoadAllocation[] = [];
    for (const raw of payload.data.siteStaticLoadAllocations) {
      const parsed = parseStaticLoadAllocation(raw);
      if (!parsed) {
        return {
          state: "unavailable",
          message: "Load management data could not be loaded. Try again shortly.",
        };
      }
      allocations.push(parsed);
    }

    const remainingRaw = payload.data?.siteRemainingImportAmps;
    const remainingAmps =
      remainingRaw === null || remainingRaw === undefined
        ? null
        : typeof remainingRaw === "number" && Number.isFinite(remainingRaw)
          ? remainingRaw
          : null;
    if (
      remainingRaw !== null &&
      remainingRaw !== undefined &&
      remainingAmps === null
    ) {
      return {
        state: "unavailable",
        message: "Load management data could not be loaded. Try again shortly.",
      };
    }

    return {
      state: "live",
      status,
      siteId,
      importLimit,
      allocations,
      remainingAmps,
    };
  } catch {
    return {
      state: "unavailable",
      message: "Load management data could not be loaded. Try again shortly.",
    };
  }
}
