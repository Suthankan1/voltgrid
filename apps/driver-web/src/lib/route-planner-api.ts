import {
  interpretRoutePlan,
  interpretRoutePlannerStatus,
  type RoutePlanLike,
  type RoutePlanStopLike,
  type RoutePlannerStatusLike,
} from "./route-planner-policy";

export type RoutePlannerSnapshot =
  | {
      state: "live";
      gate: RoutePlannerStatusLike;
      plan: RoutePlanLike | null;
      interpretation: ReturnType<typeof interpretRoutePlan>;
      gateInterpretation: ReturnType<typeof interpretRoutePlannerStatus>;
    }
  | {
      state: "unavailable";
      message: string;
      interpretation: ReturnType<typeof interpretRoutePlan>;
      gateInterpretation: ReturnType<typeof interpretRoutePlannerStatus>;
    };

const STATUS_SELECTION = `
    routePlannerStatus(organizationId: $organizationId) {
      licensedRoutingProviderMode
      liveProviderAllowed
      syntheticPlansAllowed
      arrivalSocGuaranteed
      chargerAvailabilityGuaranteed
    }
`;

const STATUS_QUERY = `query DriverRoutingStatus($organizationId: ID!) { ${STATUS_SELECTION} }`;

const ROUTE_PLANNER_QUERY = `
  query DriverRoutePlanner($organizationId: ID!, $planId: ID!) {
    ${STATUS_SELECTION}
    routePlan(organizationId: $organizationId, planId: $planId) {
      id
      organizationId
      driverSubjectId
      originLat
      originLon
      destLat
      destLon
      vehicleId
      connectorType
      locationConsent
      status
      uncertaintyNote
      stops {
        id
        sequenceNo
        stationId
        stopLat
        stopLon
        freshnessStatus
        estimatedStopMinutes
      }
      arrivalSocGuaranteed
      chargerAvailabilityGuaranteed
      createdAt
    }
  }
`;

/** Session-derived headers only — never STATION_GRAPHQL_AUTHORIZATION (AUD-NEW-002). */
function resolveAuthHeaders(explicit?: Record<string, string> | null): Record<string, string> {
  if (!explicit || Object.keys(explicit).length === 0) return {};
  return { ...explicit };
}

function parseGate(value: unknown): RoutePlannerStatusLike | null {
  if (value === null || typeof value !== "object" || Array.isArray(value)) return null;
  const node = value as Record<string, unknown>;
  if (
    typeof node.licensedRoutingProviderMode !== "string" ||
    typeof node.liveProviderAllowed !== "boolean" ||
    typeof node.syntheticPlansAllowed !== "boolean" ||
    typeof node.arrivalSocGuaranteed !== "boolean" ||
    typeof node.chargerAvailabilityGuaranteed !== "boolean"
  ) {
    return null;
  }
  return {
    licensedRoutingProviderMode: node.licensedRoutingProviderMode,
    liveProviderAllowed: node.liveProviderAllowed,
    syntheticPlansAllowed: node.syntheticPlansAllowed,
    arrivalSocGuaranteed: node.arrivalSocGuaranteed,
    chargerAvailabilityGuaranteed: node.chargerAvailabilityGuaranteed,
  };
}

function parseStop(value: unknown): RoutePlanStopLike | null {
  if (value === null || typeof value !== "object" || Array.isArray(value)) return null;
  const node = value as Record<string, unknown>;
  if (
    typeof node.id !== "string" ||
    typeof node.sequenceNo !== "number" ||
    typeof node.stopLat !== "string" ||
    typeof node.stopLon !== "string" ||
    typeof node.freshnessStatus !== "string" ||
    !(node.stationId === null || typeof node.stationId === "string") ||
    !(node.estimatedStopMinutes === null || typeof node.estimatedStopMinutes === "number")
  ) {
    return null;
  }
  return {
    id: node.id,
    sequenceNo: node.sequenceNo,
    stationId: node.stationId,
    stopLat: node.stopLat,
    stopLon: node.stopLon,
    freshnessStatus: node.freshnessStatus,
    estimatedStopMinutes: node.estimatedStopMinutes,
  };
}

function parsePlan(value: unknown): RoutePlanLike | null {
  if (value === null || typeof value !== "object" || Array.isArray(value)) return null;
  const node = value as Record<string, unknown>;
  if (
    typeof node.id !== "string" ||
    typeof node.organizationId !== "string" ||
    typeof node.driverSubjectId !== "string" ||
    typeof node.originLat !== "string" ||
    typeof node.originLon !== "string" ||
    typeof node.destLat !== "string" ||
    typeof node.destLon !== "string" ||
    typeof node.locationConsent !== "boolean" ||
    typeof node.status !== "string" ||
    typeof node.uncertaintyNote !== "string" ||
    typeof node.arrivalSocGuaranteed !== "boolean" ||
    typeof node.chargerAvailabilityGuaranteed !== "boolean" ||
    typeof node.createdAt !== "string" ||
    !Array.isArray(node.stops) ||
    !(node.vehicleId === null || typeof node.vehicleId === "string") ||
    !(node.connectorType === null || typeof node.connectorType === "string")
  ) {
    return null;
  }
  const stops = node.stops.map(parseStop).filter((row): row is RoutePlanStopLike => row !== null);
  if (stops.length !== node.stops.length) return null;
  return {
    id: node.id,
    organizationId: node.organizationId,
    driverSubjectId: node.driverSubjectId,
    originLat: node.originLat,
    originLon: node.originLon,
    destLat: node.destLat,
    destLon: node.destLon,
    vehicleId: node.vehicleId,
    connectorType: node.connectorType,
    locationConsent: node.locationConsent,
    status: node.status,
    uncertaintyNote: node.uncertaintyNote,
    stops,
    arrivalSocGuaranteed: node.arrivalSocGuaranteed,
    chargerAvailabilityGuaranteed: node.chargerAvailabilityGuaranteed,
    createdAt: node.createdAt,
  };
}

export async function getDriverRoutePlanner(input?: {
  organizationId?: string | null;
  planId?: string | null;
  authHeaders?: Record<string, string>;
}): Promise<RoutePlannerSnapshot> {
  const emptyInterp = interpretRoutePlan(null);
  const emptyGate = interpretRoutePlannerStatus(null);
  const organizationId = input?.organizationId?.trim() || "";
  if (!organizationId) {
    return {
      state: "unavailable",
      message: "Organization is required for route planner.",
      interpretation: emptyInterp,
      gateInterpretation: emptyGate,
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
      gateInterpretation: emptyGate,
    };
  }

  const planId = input?.planId?.trim() || "";
  const includePlan = planId.length > 0;

  try {
    const response = await fetch(endpoint, {
      method: "POST",
      headers: {
        "Content-Type": "application/json",
        ...resolveAuthHeaders(input?.authHeaders),
      },
      body: JSON.stringify({
        query: includePlan ? ROUTE_PLANNER_QUERY : STATUS_QUERY,
        variables: includePlan ? { organizationId, planId } : { organizationId },
      }),
      cache: "no-store",
      redirect: "error",
      signal: AbortSignal.timeout(5000),
    });

    if (!response.ok) {
      return {
        state: "unavailable",
        message: `Station API returned HTTP ${response.status}.`,
        interpretation: emptyInterp,
        gateInterpretation: emptyGate,
      };
    }

    const payload = (await response.json()) as {
      data?: {
        routePlannerStatus?: unknown;
        routePlan?: unknown;
      };
      errors?: Array<{ message?: string }>;
    };

    if (payload.errors?.length || !payload.data?.routePlannerStatus) {
      return {
        state: "unavailable",
        message: "Route planner could not be loaded.",
        interpretation: emptyInterp,
        gateInterpretation: emptyGate,
      };
    }

    const gate = parseGate(payload.data.routePlannerStatus);
    if (!gate) {
      return {
        state: "unavailable",
        message: "Route planner status was malformed.",
        interpretation: emptyInterp,
        gateInterpretation: emptyGate,
      };
    }

    let plan: RoutePlanLike | null = null;
    if (includePlan) {
      if (payload.data.routePlan == null) {
        return {
          state: "unavailable",
          message: "Route plan was not found for the given id.",
          interpretation: emptyInterp,
          gateInterpretation: interpretRoutePlannerStatus(gate),
        };
      }
      plan = parsePlan(payload.data.routePlan);
      if (!plan || plan.id !== planId || plan.organizationId !== organizationId) {
        return {
          state: "unavailable",
          message: "Route plan payload was malformed.",
          interpretation: emptyInterp,
          gateInterpretation: interpretRoutePlannerStatus(gate),
        };
      }
    }

    return {
      state: "live",
      gate,
      plan,
      interpretation: interpretRoutePlan(plan),
      gateInterpretation: interpretRoutePlannerStatus(gate),
    };
  } catch {
    return {
      state: "unavailable",
      message: "Route planner request failed.",
      interpretation: emptyInterp,
      gateInterpretation: emptyGate,
    };
  }
}
