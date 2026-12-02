import {
  interpretMicromobilityStatus,
  type MicromobilityStatusLike,
} from "./micromobility-profile-policy";

export type MicromobilitySnapshot =
  | {
      state: "live";
      status: MicromobilityStatusLike;
      interpretation: ReturnType<typeof interpretMicromobilityStatus>;
    }
  | {
      state: "unavailable";
      message: string;
      interpretation: ReturnType<typeof interpretMicromobilityStatus>;
    };

const MICROMOBILITY_STATUS_QUERY = `
  query DriverMicromobilityStatus($organizationId: ID!) {
    micromobilityStatus(organizationId: $organizationId) {
      batterySwapMode
      batterySwapAllowed
      profileRegistrationAllowed
    }
  }
`;

function envAuthHeaders(): Record<string, string> {
  const token =
    typeof process !== "undefined" && process.env?.STATION_GRAPHQL_AUTHORIZATION
      ? process.env.STATION_GRAPHQL_AUTHORIZATION.trim()
      : "";
  if (!token) return {};
  return { Authorization: token.startsWith("Bearer ") ? token : `Bearer ${token}` };
}

function parseStatus(value: unknown): MicromobilityStatusLike | null {
  if (value === null || typeof value !== "object" || Array.isArray(value)) return null;
  const node = value as Record<string, unknown>;
  if (
    typeof node.batterySwapMode !== "string" ||
    typeof node.batterySwapAllowed !== "boolean" ||
    typeof node.profileRegistrationAllowed !== "boolean"
  ) {
    return null;
  }
  return {
    batterySwapMode: node.batterySwapMode,
    batterySwapAllowed: node.batterySwapAllowed,
    profileRegistrationAllowed: node.profileRegistrationAllowed,
  };
}

export async function getMicromobilityStatus(input?: {
  organizationId?: string | null;
  authHeaders?: Record<string, string>;
}): Promise<MicromobilitySnapshot> {
  const empty = interpretMicromobilityStatus(null);
  const organizationId = input?.organizationId?.trim() || "";
  if (!organizationId) {
    return {
      state: "unavailable",
      message: "Organization is required for micromobility status.",
      interpretation: empty,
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
      interpretation: empty,
    };
  }

  try {
    const response = await fetch(endpoint, {
      method: "POST",
      headers: {
        "Content-Type": "application/json",
        ...(input?.authHeaders && Object.keys(input.authHeaders).length > 0
          ? input.authHeaders
          : envAuthHeaders()),
      },
      body: JSON.stringify({
        query: MICROMOBILITY_STATUS_QUERY,
        variables: { organizationId },
      }),
      cache: "no-store",
      signal: AbortSignal.timeout(5000),
    });

    if (!response.ok) {
      return {
        state: "unavailable",
        message: `Station API returned HTTP ${response.status}.`,
        interpretation: empty,
      };
    }

    const payload = (await response.json()) as {
      data?: { micromobilityStatus?: unknown };
      errors?: Array<{ message?: string }>;
    };

    if (payload.errors?.length || !payload.data?.micromobilityStatus) {
      return {
        state: "unavailable",
        message: "Micromobility status could not be loaded.",
        interpretation: empty,
      };
    }

    const status = parseStatus(payload.data.micromobilityStatus);
    if (!status) {
      return {
        state: "unavailable",
        message: "Micromobility status payload was malformed.",
        interpretation: empty,
      };
    }

    return {
      state: "live",
      status,
      interpretation: interpretMicromobilityStatus(status),
    };
  } catch {
    return {
      state: "unavailable",
      message: "Micromobility status request failed.",
      interpretation: empty,
    };
  }
}
