import { getAuthHeaders } from "./auth";
import type { GatewayStatusLike } from "./gateway-policy";

export type GatewaySnapshot =
  | {
      state: "live";
      status: GatewayStatusLike;
    }
  | {
      state: "unavailable";
      message: string;
    };

const STATUS_QUERY = `
  query OperatorLicensedGatewayStatus($organizationId: ID!) {
    licensedGatewayStatus(organizationId: $organizationId) {
      liveMode
      liveCaptureAllowed
      sandboxIntentsAllowed
      panCvvAccepted
      compliantPaymentOptions
    }
  }
`;

export function parseGatewayStatus(value: unknown): GatewayStatusLike | null {
  if (value === null || typeof value !== "object" || Array.isArray(value)) {
    return null;
  }
  const node = value as Record<string, unknown>;
  if (
    typeof node.liveMode !== "string" ||
    typeof node.liveCaptureAllowed !== "boolean" ||
    typeof node.sandboxIntentsAllowed !== "boolean" ||
    typeof node.panCvvAccepted !== "boolean" ||
    !Array.isArray(node.compliantPaymentOptions) ||
    !node.compliantPaymentOptions.every(option => typeof option === "string")
  ) {
    return null;
  }
  return {
    liveMode: node.liveMode,
    liveCaptureAllowed: node.liveCaptureAllowed,
    sandboxIntentsAllowed: node.sandboxIntentsAllowed,
    panCvvAccepted: node.panCvvAccepted,
    compliantPaymentOptions: node.compliantPaymentOptions as string[],
  };
}

/**
 * Loads PAY-02 licensed gateway status.
 * Missing organization or malformed payloads stay unavailable.
 */
export async function getGatewaySnapshot(
  organizationId: string | null | undefined,
): Promise<GatewaySnapshot> {
  const endpoint = process.env.STATION_GRAPHQL_URL;
  if (!endpoint) {
    return { state: "unavailable", message: "Station API is not configured." };
  }
  if (!organizationId) {
    return {
      state: "unavailable",
      message: "Active organization is required to load gateway status.",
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
        query: STATUS_QUERY,
        variables: { organizationId },
      }),
      cache: "no-store",
      redirect: "error",
      signal: AbortSignal.timeout(5000),
    });

    if (!response.ok) {
      return {
        state: "unavailable",
        message: "Gateway status could not be loaded. Try again shortly.",
      };
    }

    const payload = (await response.json()) as {
      data?: { licensedGatewayStatus?: unknown };
      errors?: Array<{ message?: string }>;
    };

    if (Array.isArray(payload.errors) && payload.errors.length > 0) {
      return {
        state: "unavailable",
        message: "Gateway status could not be loaded. Try again shortly.",
      };
    }

    const status = parseGatewayStatus(payload.data?.licensedGatewayStatus);
    if (!status) {
      return {
        state: "unavailable",
        message: "Gateway status could not be loaded. Try again shortly.",
      };
    }

    return { state: "live", status };
  } catch {
    return {
      state: "unavailable",
      message: "Gateway status could not be loaded. Try again shortly.",
    };
  }
}
