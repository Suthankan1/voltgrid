import {
  DISABLED_DRIVER_SHELL_STATUS,
  interpretDriverShellStatus,
  validDriverShellStatus,
  type DriverShellStatusSnapshot,
} from "./driver-shell-status-policy";

export type {
  DriverShellStatusPayload,
  DriverShellStatusSnapshot,
} from "./driver-shell-status-policy";
export {
  DISABLED_DRIVER_SHELL_STATUS,
  interpretDriverShellStatus,
  mayCacheSensitiveFinancialFromShell,
  validDriverShellStatus,
} from "./driver-shell-status-policy";

/**
 * DRV-01 GraphQL product surface from Station (`driverShellStatus`).
 * Fail-closed without inventing live remote/payment/map enablement.
 */

const DRIVER_SHELL_STATUS_QUERY = `
  query DriverShellStatus($organizationId: ID!) {
    driverShellStatus(organizationId: $organizationId) {
      liveRemoteStartStop
      licensedPaymentCapture
      licensedMapTiles
      offlineSensitiveFinancialCache
      nativeTranslationReviewComplete
      chargerOfflineAuthorization
      universalOfflineStart
      shellRoutesDocumented
    }
  }
`;

/** Session-derived headers only — never STATION_GRAPHQL_AUTHORIZATION (AUD-NEW-002). */
function resolveAuthHeaders(explicit?: Record<string, string> | null): Record<string, string> {
  if (!explicit || Object.keys(explicit).length === 0) return {};
  return { ...explicit };
}

export async function getDriverShellStatus(
  organizationId: string | null | undefined,
  authHeaders?: Record<string, string> | null,
): Promise<DriverShellStatusSnapshot> {
  const org = typeof organizationId === "string" ? organizationId.trim() : "";
  if (!org) {
    return {
      state: "missing",
      status: { ...DISABLED_DRIVER_SHELL_STATUS },
      detail: "Organization context is required to load driver shell status.",
    };
  }

  const endpoint =
    typeof process !== "undefined" && process.env?.STATION_GRAPHQL_URL
      ? process.env.STATION_GRAPHQL_URL.trim()
      : "";
  if (!endpoint) {
    return {
      state: "unavailable",
      status: { ...DISABLED_DRIVER_SHELL_STATUS },
      detail: "Station API is not configured.",
    };
  }

  try {
    const response = await fetch(endpoint, {
      method: "POST",
      headers: {
        "Content-Type": "application/json",
        ...resolveAuthHeaders(authHeaders),
      },
      body: JSON.stringify({
        query: DRIVER_SHELL_STATUS_QUERY,
        variables: { organizationId: org },
      }),
      cache: "no-store",
      redirect: "error",
      signal: AbortSignal.timeout(5000),
    });

    if (!response.ok) {
      return {
        state: "unavailable",
        status: { ...DISABLED_DRIVER_SHELL_STATUS },
        detail: `Station API returned HTTP ${response.status}.`,
      };
    }

    const payload = (await response.json()) as {
      data?: { driverShellStatus?: unknown };
      errors?: Array<{ message?: string }>;
    };

    const raw = payload.data?.driverShellStatus;
    if (!validDriverShellStatus(raw) || payload.errors?.length) {
      return {
        state: "unavailable",
        status: { ...DISABLED_DRIVER_SHELL_STATUS },
        detail: "Driver shell status could not be loaded.",
      };
    }

    const interpreted = interpretDriverShellStatus(raw);
    return { state: "live", status: interpreted.status, detail: interpreted.detail };
  } catch {
    return {
      state: "unavailable",
      status: { ...DISABLED_DRIVER_SHELL_STATUS },
      detail: "Station API could not be reached for driver shell status.",
    };
  }
}
