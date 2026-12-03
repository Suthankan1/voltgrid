import { getAuthHeaders } from "./auth";
import type { MicromobilityStatusLike } from "./micromobility-policy";

export type MicromobilityEvseCapability = {
  id: string;
  organizationId: string;
  stationId: string;
  evseId: number;
  supportedVehicleClass: string;
  connectorType: string;
  supportsCharging: boolean;
  supportsBatterySwap: boolean;
  capabilitySource: string;
  verifiedAt: string | null;
  status: string;
  createdAt: string;
};

export type MicromobilitySnapshot =
  | {
      state: "live";
      status: MicromobilityStatusLike;
      capabilities: MicromobilityEvseCapability[];
      stationId: string | null;
      evseId: number | null;
    }
  | {
      state: "unavailable";
      message: string;
    };

const MICROMOBILITY_STATUS_QUERY = `
  query OperatorMicromobilityStatus($organizationId: ID!) {
    micromobilityStatus(organizationId: $organizationId) {
      batterySwapMode
      batterySwapAllowed
      profileRegistrationAllowed
    }
  }
`;

const MICROMOBILITY_CAPABILITIES_QUERY = `
  query OperatorMicromobilityCapabilities(
    $organizationId: ID!
    $stationId: ID!
    $evseId: Int!
  ) {
    micromobilityStatus(organizationId: $organizationId) {
      batterySwapMode
      batterySwapAllowed
      profileRegistrationAllowed
    }
    micromobilityEvseCapabilities(
      organizationId: $organizationId
      stationId: $stationId
      evseId: $evseId
    ) {
      id
      organizationId
      stationId
      evseId
      supportedVehicleClass
      connectorType
      supportsCharging
      supportsBatterySwap
      capabilitySource
      verifiedAt
      status
      createdAt
    }
  }
`;

export function parseMicromobilityStatus(
  value: unknown,
): MicromobilityStatusLike | null {
  if (value === null || typeof value !== "object" || Array.isArray(value)) {
    return null;
  }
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

export function parseMicromobilityEvseCapability(
  value: unknown,
): MicromobilityEvseCapability | null {
  if (value === null || typeof value !== "object" || Array.isArray(value)) {
    return null;
  }
  const node = value as Record<string, unknown>;
  if (
    typeof node.id !== "string" ||
    typeof node.organizationId !== "string" ||
    typeof node.stationId !== "string" ||
    typeof node.evseId !== "number" ||
    typeof node.supportedVehicleClass !== "string" ||
    typeof node.connectorType !== "string" ||
    typeof node.supportsCharging !== "boolean" ||
    typeof node.supportsBatterySwap !== "boolean" ||
    typeof node.capabilitySource !== "string" ||
    typeof node.status !== "string" ||
    typeof node.createdAt !== "string" ||
    !(node.verifiedAt === null || typeof node.verifiedAt === "string")
  ) {
    return null;
  }
  return {
    id: node.id,
    organizationId: node.organizationId,
    stationId: node.stationId,
    evseId: node.evseId,
    supportedVehicleClass: node.supportedVehicleClass,
    connectorType: node.connectorType,
    supportsCharging: node.supportsCharging,
    supportsBatterySwap: node.supportsBatterySwap,
    capabilitySource: node.capabilitySource,
    verifiedAt: node.verifiedAt,
    status: node.status,
    createdAt: node.createdAt,
  };
}

/**
 * Loads MIC-01 micromobility status + optional EVSE capabilities.
 * Missing organization/station/evse or malformed payloads stay unavailable.
 */
export async function getMicromobilitySnapshot(input: {
  organizationId: string | null | undefined;
  stationId?: string | null;
  evseId?: string | number | null;
}): Promise<MicromobilitySnapshot> {
  const endpoint = process.env.STATION_GRAPHQL_URL;
  if (!endpoint) {
    return { state: "unavailable", message: "Station API is not configured." };
  }
  if (!input.organizationId) {
    return {
      state: "unavailable",
      message: "Active organization is required to load micromobility status.",
    };
  }

  const stationId = input.stationId?.toString().trim() || "";
  const evseRaw = input.evseId;
  const evseParsed =
    typeof evseRaw === "number"
      ? evseRaw
      : typeof evseRaw === "string" && evseRaw.trim()
        ? Number.parseInt(evseRaw.trim(), 10)
        : NaN;
  const includeCapabilities =
    stationId.length > 0 && Number.isInteger(evseParsed) && evseParsed > 0;

  try {
    const response = await fetch(endpoint, {
      method: "POST",
      headers: {
        "Content-Type": "application/json",
        ...(await getAuthHeaders()),
      },
      body: JSON.stringify({
        query: includeCapabilities
          ? MICROMOBILITY_CAPABILITIES_QUERY
          : MICROMOBILITY_STATUS_QUERY,
        variables: includeCapabilities
          ? {
              organizationId: input.organizationId,
              stationId,
              evseId: evseParsed,
            }
          : { organizationId: input.organizationId },
      }),
      cache: "no-store",
      redirect: "error",
      signal: AbortSignal.timeout(5000),
    });

    if (!response.ok) {
      return {
        state: "unavailable",
        message: "Micromobility data could not be loaded. Try again shortly.",
      };
    }

    const payload = (await response.json()) as {
      data?: {
        micromobilityStatus?: unknown;
        micromobilityEvseCapabilities?: unknown;
      };
      errors?: Array<{ message?: string }>;
    };

    if (Array.isArray(payload.errors) && payload.errors.length > 0) {
      return {
        state: "unavailable",
        message: "Micromobility data could not be loaded. Try again shortly.",
      };
    }

    const status = parseMicromobilityStatus(payload.data?.micromobilityStatus);
    if (!status) {
      return {
        state: "unavailable",
        message: "Micromobility data could not be loaded. Try again shortly.",
      };
    }

    if (!includeCapabilities) {
      return {
        state: "live",
        status,
        capabilities: [],
        stationId: null,
        evseId: null,
      };
    }

    if (!Array.isArray(payload.data?.micromobilityEvseCapabilities)) {
      return {
        state: "unavailable",
        message: "Micromobility data could not be loaded. Try again shortly.",
      };
    }

    const capabilities: MicromobilityEvseCapability[] = [];
    for (const raw of payload.data.micromobilityEvseCapabilities) {
      const parsed = parseMicromobilityEvseCapability(raw);
      if (!parsed) {
        return {
          state: "unavailable",
          message: "Micromobility data could not be loaded. Try again shortly.",
        };
      }
      capabilities.push(parsed);
    }

    return {
      state: "live",
      status,
      capabilities,
      stationId,
      evseId: evseParsed,
    };
  } catch {
    return {
      state: "unavailable",
      message: "Micromobility data could not be loaded. Try again shortly.",
    };
  }
}
