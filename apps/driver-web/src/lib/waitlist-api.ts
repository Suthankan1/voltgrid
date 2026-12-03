import {
  interpretWaitlistEntries,
  interpretWaitlistGateStatus,
  type WaitlistEntryLike,
  type WaitlistStatusGateLike,
} from "./waitlist-profile-policy";

export type WaitlistTarget = {
  stationId: string;
  evseId: number;
};

export type WaitlistSnapshot =
  | {
      state: "live";
      gate: WaitlistStatusGateLike;
      entries: WaitlistEntryLike[];
      target: WaitlistTarget | null;
      gateInterpretation: ReturnType<typeof interpretWaitlistGateStatus>;
      interpretation: ReturnType<typeof interpretWaitlistEntries>;
    }
  | {
      state: "unavailable";
      message: string;
      target: WaitlistTarget | null;
      gateInterpretation: ReturnType<typeof interpretWaitlistGateStatus>;
      interpretation: ReturnType<typeof interpretWaitlistEntries>;
    };

const WAITLIST_GATE_QUERY = `
  query DriverWaitlistGate($organizationId: ID!) {
    waitlistStatus(organizationId: $organizationId) {
      guaranteedStartTimeMode
      guaranteedStartEnabled
      minEtaSamples
      etaAlwaysUncertain
    }
  }
`;

const WAITLIST_LIST_QUERY = `
  query DriverStationWaitlist($organizationId: ID!, $stationId: ID!, $evseId: Int!) {
    waitlistStatus(organizationId: $organizationId) {
      guaranteedStartTimeMode
      guaranteedStartEnabled
      minEtaSamples
      etaAlwaysUncertain
    }
    stationWaitlist(organizationId: $organizationId, stationId: $stationId, evseId: $evseId) {
      id
      organizationId
      driverSubjectId
      stationId
      evseId
      position
      status
      expiresAt
      etaSeconds
      etaSampleSize
      etaUncertain
      guaranteedStartClaimed
    }
  }
`;

/** Session-derived headers only — never STATION_GRAPHQL_AUTHORIZATION (AUD-NEW-002). */
function resolveAuthHeaders(explicit?: Record<string, string> | null): Record<string, string> {
  if (!explicit || Object.keys(explicit).length === 0) return {};
  return { ...explicit };
}

export function parseWaitlistTarget(station: unknown, evse: unknown): WaitlistTarget | null {
  if (typeof station !== "string" || !station.trim() || typeof evse !== "string") return null;
  if (!/^\d+$/.test(evse.trim())) return null;
  const evseId = Number(evse.trim());
  if (evseId < 1 || evseId > 2_147_483_647) return null;
  return { stationId: station.trim(), evseId };
}

export function resolveWaitlistTarget(): WaitlistTarget | null {
  const stationId =
    typeof process !== "undefined" && process.env?.DRIVER_WAITLIST_STATION_ID
      ? process.env.DRIVER_WAITLIST_STATION_ID.trim()
      : "";
  const rawEvse =
    typeof process !== "undefined" && process.env?.DRIVER_WAITLIST_EVSE_ID
      ? process.env.DRIVER_WAITLIST_EVSE_ID.trim()
      : "";
  return parseWaitlistTarget(stationId, rawEvse);
}

function parseGate(value: unknown): WaitlistStatusGateLike | null {
  if (value === null || typeof value !== "object" || Array.isArray(value)) return null;
  const node = value as Record<string, unknown>;
  if (
    typeof node.guaranteedStartTimeMode !== "string" ||
    typeof node.guaranteedStartEnabled !== "boolean" ||
    typeof node.minEtaSamples !== "number" ||
    typeof node.etaAlwaysUncertain !== "boolean"
  ) {
    return null;
  }
  return {
    guaranteedStartTimeMode: node.guaranteedStartTimeMode,
    guaranteedStartEnabled: node.guaranteedStartEnabled,
    minEtaSamples: node.minEtaSamples,
    etaAlwaysUncertain: node.etaAlwaysUncertain,
  };
}

function parseEntry(value: unknown): WaitlistEntryLike | null {
  if (value === null || typeof value !== "object" || Array.isArray(value)) return null;
  const node = value as Record<string, unknown>;
  if (
    typeof node.id !== "string" ||
    typeof node.organizationId !== "string" ||
    typeof node.driverSubjectId !== "string" ||
    typeof node.stationId !== "string" ||
    typeof node.evseId !== "number" ||
    typeof node.position !== "number" ||
    typeof node.status !== "string" ||
    typeof node.expiresAt !== "string" ||
    typeof node.etaSampleSize !== "number" ||
    typeof node.etaUncertain !== "boolean" ||
    typeof node.guaranteedStartClaimed !== "boolean" ||
    !(node.etaSeconds === null || typeof node.etaSeconds === "number")
  ) {
    return null;
  }
  return {
    id: node.id,
    organizationId: node.organizationId,
    driverSubjectId: node.driverSubjectId,
    stationId: node.stationId,
    evseId: node.evseId,
    position: node.position,
    status: node.status,
    expiresAt: node.expiresAt,
    etaSeconds: node.etaSeconds,
    etaSampleSize: node.etaSampleSize,
    etaUncertain: node.etaUncertain,
    guaranteedStartClaimed: node.guaranteedStartClaimed,
  };
}

export async function getDriverWaitlist(input?: {
  organizationId?: string | null;
  target?: WaitlistTarget | null;
  authHeaders?: Record<string, string>;
}): Promise<WaitlistSnapshot> {
  const emptyGate = interpretWaitlistGateStatus(null);
  const emptyInterp = interpretWaitlistEntries(null);
  const target = input?.target === undefined ? resolveWaitlistTarget() : input.target;
  const organizationId = input?.organizationId?.trim() || "";
  if (!organizationId) {
    return {
      state: "unavailable",
      message: "Organization is required for waitlist.",
      target,
      gateInterpretation: emptyGate,
      interpretation: emptyInterp,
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
      target,
      gateInterpretation: emptyGate,
      interpretation: emptyInterp,
    };
  }

  try {
    const useList = target != null;
    const response = await fetch(endpoint, {
      method: "POST",
      headers: {
        "Content-Type": "application/json",
        ...resolveAuthHeaders(input?.authHeaders),
      },
      body: JSON.stringify(
        useList
          ? {
              query: WAITLIST_LIST_QUERY,
              variables: {
                organizationId,
                stationId: target!.stationId,
                evseId: target!.evseId,
              },
            }
          : {
              query: WAITLIST_GATE_QUERY,
              variables: { organizationId },
            },
      ),
      cache: "no-store",
      redirect: "error",
      signal: AbortSignal.timeout(5000),
    });

    if (!response.ok) {
      return {
        state: "unavailable",
        message: `Station API returned HTTP ${response.status}.`,
        target,
        gateInterpretation: emptyGate,
        interpretation: emptyInterp,
      };
    }

    const payload = (await response.json()) as {
      data?: {
        waitlistStatus?: unknown;
        stationWaitlist?: unknown;
      };
      errors?: Array<{ message?: string }>;
    };

    if (payload.errors?.length || !payload.data?.waitlistStatus) {
      return {
        state: "unavailable",
        message: "Waitlist could not be loaded.",
        target,
        gateInterpretation: emptyGate,
        interpretation: emptyInterp,
      };
    }

    const gate = parseGate(payload.data.waitlistStatus);
    if (!gate) {
      return {
        state: "unavailable",
        message: "Waitlist gate status was malformed.",
        target,
        gateInterpretation: emptyGate,
        interpretation: emptyInterp,
      };
    }

    let entries: WaitlistEntryLike[] = [];
    if (useList) {
      if (!Array.isArray(payload.data.stationWaitlist)) {
        return {
          state: "unavailable",
          message: "Waitlist entries could not be loaded.",
          target,
          gateInterpretation: emptyGate,
          interpretation: emptyInterp,
        };
      }
      entries = payload.data.stationWaitlist
        .map(parseEntry)
        .filter((row): row is WaitlistEntryLike => row !== null);
      if (entries.length !== payload.data.stationWaitlist.length) {
        return {
          state: "unavailable",
          message: "Waitlist entry payload was malformed.",
          target,
          gateInterpretation: emptyGate,
          interpretation: emptyInterp,
        };
      }
    }

    return {
      state: "live",
      gate,
      entries,
      target,
      gateInterpretation: interpretWaitlistGateStatus(gate),
      interpretation: interpretWaitlistEntries(useList ? entries : []),
    };
  } catch {
    return {
      state: "unavailable",
      message: "Waitlist request failed.",
      target,
      gateInterpretation: emptyGate,
      interpretation: emptyInterp,
    };
  }
}
