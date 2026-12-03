import { getAuthHeaders } from "./auth";
import type { LankaQrStatusLike } from "./lankaqr-policy";

export type LankaQrSnapshot =
  | {
      state: "live";
      status: LankaQrStatusLike;
    }
  | {
      state: "unavailable";
      message: string;
    };

const STATUS_QUERY = `
  query OperatorLankaQrStatus($organizationId: ID!) {
    lankaQrStatus(organizationId: $organizationId) {
      captureMode
      liveCaptureAllowed
      sandboxIntentsAllowed
    }
  }
`;

export function parseLankaQrStatus(value: unknown): LankaQrStatusLike | null {
  if (value === null || typeof value !== "object" || Array.isArray(value)) {
    return null;
  }
  const node = value as Record<string, unknown>;
  if (
    typeof node.captureMode !== "string" ||
    typeof node.liveCaptureAllowed !== "boolean" ||
    typeof node.sandboxIntentsAllowed !== "boolean"
  ) {
    return null;
  }
  return {
    captureMode: node.captureMode,
    liveCaptureAllowed: node.liveCaptureAllowed,
    sandboxIntentsAllowed: node.sandboxIntentsAllowed,
  };
}

/**
 * Loads PAY-03 LANKAQR status.
 * Missing organization or malformed payloads stay unavailable.
 */
export async function getLankaQrSnapshot(
  organizationId: string | null | undefined,
): Promise<LankaQrSnapshot> {
  const endpoint = process.env.STATION_GRAPHQL_URL;
  if (!endpoint) {
    return { state: "unavailable", message: "Station API is not configured." };
  }
  if (!organizationId) {
    return {
      state: "unavailable",
      message: "Active organization is required to load LANKAQR status.",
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
        message: "LANKAQR status could not be loaded. Try again shortly.",
      };
    }

    const payload = (await response.json()) as {
      data?: { lankaQrStatus?: unknown };
      errors?: Array<{ message?: string }>;
    };

    if (Array.isArray(payload.errors) && payload.errors.length > 0) {
      return {
        state: "unavailable",
        message: "LANKAQR status could not be loaded. Try again shortly.",
      };
    }

    const status = parseLankaQrStatus(payload.data?.lankaQrStatus);
    if (!status) {
      return {
        state: "unavailable",
        message: "LANKAQR status could not be loaded. Try again shortly.",
      };
    }

    return { state: "live", status };
  } catch {
    return {
      state: "unavailable",
      message: "LANKAQR status could not be loaded. Try again shortly.",
    };
  }
}
