import {
  interpretLiveSessionSnapshot,
  offlineSessionStatusLabel,
  type MeasurementFreshness,
} from "./live-session-policy";

export type LiveSessionTarget = {
  organizationId: string | null;
  stationId: string;
  transactionId: string;
};

export type LiveSessionProjection = {
  stationId: string;
  transactionId: string;
  evseId: number;
  lifecycleStatus: string;
  startedAt: string | null;
  endedAt: string | null;
  elapsedSeconds: number | null;
  deliveredEnergyStatus: string;
  deliveredEnergyKwh: number | null;
  latestPowerKw: number | null;
  socPercent: number | null;
  lastSampledAt: string | null;
  measurementFreshness: MeasurementFreshness;
  estimateStatus: string;
  estimatedCostLkr: number | null;
  transportMode: string;
  paymentDisplayMode: string;
  unknownFields: string[];
  detail: string | null;
};

export type LiveSessionSnapshot =
  | {
      state: "live";
      session: LiveSessionProjection;
      interpretation: ReturnType<typeof interpretLiveSessionSnapshot>;
      statusLabel: string;
    }
  | {
      state: "missing";
      message: string;
      interpretation: ReturnType<typeof interpretLiveSessionSnapshot>;
    }
  | {
      state: "unavailable";
      message: string;
      interpretation: ReturnType<typeof interpretLiveSessionSnapshot>;
    }
  | {
      state: "unconfigured";
      message: string;
      interpretation: ReturnType<typeof interpretLiveSessionSnapshot>;
    };

const LIVE_SESSION_QUERY = `
  query DriverLiveSession($stationId: ID!, $transactionId: ID!, $organizationId: ID) {
    driverLiveSession(
      stationId: $stationId
      transactionId: $transactionId
      organizationId: $organizationId
    ) {
      stationId
      transactionId
      evseId
      lifecycleStatus
      startedAt
      endedAt
      elapsedSeconds
      deliveredEnergyStatus
      deliveredEnergyKwh
      latestPowerKw
      socPercent
      lastSampledAt
      measurementFreshness
      estimateStatus
      estimatedCostLkr
      transportMode
      paymentDisplayMode
      unknownFields
      detail
    }
  }
`;

/** Session-derived headers only — never STATION_GRAPHQL_AUTHORIZATION (AUD-NEW-002). */
function resolveAuthHeaders(explicit?: Record<string, string> | null): Record<string, string> {
  if (!explicit || Object.keys(explicit).length === 0) return {};
  return { ...explicit };
}

function envTrim(name: string): string {
  return typeof process !== "undefined" && process.env?.[name]
    ? process.env[name]!.trim()
    : "";
}

/** Resolve poll target from env. Missing station/tx stays unconfigured — no invented IDs. */
export function resolveLiveSessionTarget(input?: {
  organizationId?: string | null;
  stationId?: string | null;
  transactionId?: string | null;
}): LiveSessionTarget | null {
  const organizationId =
    typeof input?.organizationId === "string" && input.organizationId.trim()
      ? input.organizationId.trim()
      : null;
  const selected = input?.stationId !== undefined || input?.transactionId !== undefined;
  const stationId = selected ? input?.stationId?.trim() : envTrim("DRIVER_SESSION_STATION_ID");
  const transactionId = selected ? input?.transactionId?.trim() : envTrim("DRIVER_SESSION_TRANSACTION_ID");
  if (!stationId || !transactionId) return null;
  return { organizationId, stationId, transactionId };
}

function parseFreshness(value: unknown): MeasurementFreshness {
  if (value === "FRESH" || value === "STALE" || value === "UNKNOWN") return value;
  return "UNKNOWN";
}

function parseSession(value: unknown): LiveSessionProjection | null {
  if (value === null || typeof value !== "object" || Array.isArray(value)) return null;
  const row = value as Record<string, unknown>;
  if (
    typeof row.stationId !== "string" ||
    typeof row.transactionId !== "string" ||
    typeof row.evseId !== "number" ||
    typeof row.lifecycleStatus !== "string" ||
    typeof row.deliveredEnergyStatus !== "string" ||
    typeof row.measurementFreshness !== "string" ||
    typeof row.estimateStatus !== "string" ||
    typeof row.transportMode !== "string" ||
    typeof row.paymentDisplayMode !== "string" ||
    !Array.isArray(row.unknownFields)
  ) {
    return null;
  }
  return {
    stationId: row.stationId,
    transactionId: row.transactionId,
    evseId: row.evseId,
    lifecycleStatus: row.lifecycleStatus,
    startedAt: typeof row.startedAt === "string" ? row.startedAt : null,
    endedAt: typeof row.endedAt === "string" ? row.endedAt : null,
    elapsedSeconds: typeof row.elapsedSeconds === "number" ? row.elapsedSeconds : null,
    deliveredEnergyStatus: row.deliveredEnergyStatus,
    deliveredEnergyKwh:
      typeof row.deliveredEnergyKwh === "number" ? row.deliveredEnergyKwh : null,
    latestPowerKw: typeof row.latestPowerKw === "number" ? row.latestPowerKw : null,
    socPercent: typeof row.socPercent === "number" ? row.socPercent : null,
    lastSampledAt: typeof row.lastSampledAt === "string" ? row.lastSampledAt : null,
    measurementFreshness: parseFreshness(row.measurementFreshness),
    estimateStatus: row.estimateStatus,
    estimatedCostLkr:
      typeof row.estimatedCostLkr === "number" ? row.estimatedCostLkr : null,
    transportMode: row.transportMode,
    paymentDisplayMode: row.paymentDisplayMode,
    unknownFields: row.unknownFields.filter((v): v is string => typeof v === "string"),
    detail: typeof row.detail === "string" ? row.detail : null,
  };
}

/**
 * DRV-05 poll-only live session fetch. Payment display stays DISABLED;
 * Accepted≠charging and Observed≠payment claims remain fail-closed in chrome.
 */
export async function getDriverLiveSession(input?: {
  organizationId?: string | null;
  stationId?: string | null;
  transactionId?: string | null;
  authHeaders?: Record<string, string>;
}): Promise<LiveSessionSnapshot> {
  const target = resolveLiveSessionTarget(input);
  if (!target) {
    return {
      state: "unconfigured",
      message:
        "Set DRIVER_SESSION_STATION_ID and DRIVER_SESSION_TRANSACTION_ID to poll a session. IDs are never invented.",
      interpretation: interpretLiveSessionSnapshot(null),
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
      interpretation: interpretLiveSessionSnapshot(null),
    };
  }

  try {
    const response = await fetch(endpoint, {
      method: "POST",
      headers: {
        "Content-Type": "application/json",
        ...resolveAuthHeaders(input?.authHeaders),
      },
      body: JSON.stringify({
        query: LIVE_SESSION_QUERY,
        variables: {
          stationId: target.stationId,
          transactionId: target.transactionId,
          organizationId: target.organizationId,
        },
      }),
      cache: "no-store",
      redirect: "error",
      signal: AbortSignal.timeout(8000),
    });
    if (!response.ok) {
      return {
        state: "unavailable",
        message: `Station GraphQL HTTP ${response.status}`,
        interpretation: interpretLiveSessionSnapshot(null),
      };
    }
    const payload = (await response.json()) as {
      data?: { driverLiveSession?: unknown };
      errors?: Array<{ message?: string }>;
    };
    if (payload.errors?.length) {
      return {
        state: "unavailable",
        message: "Live session data could not be loaded.",
        interpretation: interpretLiveSessionSnapshot(null),
      };
    }
    if (!payload.data || !Object.hasOwn(payload.data, "driverLiveSession")) {
      return {
        state: "unavailable",
        message: "Live session data could not be loaded.",
        interpretation: interpretLiveSessionSnapshot(null),
      };
    }
    if (payload.data.driverLiveSession === null) {
      return {
        state: "missing",
        message: "No live session projection for the configured station/transaction.",
        interpretation: interpretLiveSessionSnapshot(null),
      };
    }
    const session = parseSession(payload.data.driverLiveSession);
    if (!session || session.stationId !== target.stationId || session.transactionId !== target.transactionId) {
      return {
        state: "unavailable",
        message: "Invalid driverLiveSession payload",
        interpretation: interpretLiveSessionSnapshot(null),
      };
    }
    const interpretation = interpretLiveSessionSnapshot(session);
    return {
      state: "live",
      session,
      interpretation,
      statusLabel: offlineSessionStatusLabel(session.measurementFreshness),
    };
  } catch {
    return {
      state: "unavailable",
      message: "Live session data could not be loaded.",
      interpretation: interpretLiveSessionSnapshot(null),
    };
  }
}
