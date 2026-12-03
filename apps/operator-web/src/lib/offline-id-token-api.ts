import { getAuthHeaders } from "./auth";
import {
  interpretOfflineIdTokenStatus,
  type OfflineIdTokenLocalListStatusLike,
} from "./offline-id-token-policy";

export type OfflineIdTokenLocalListStatus = OfflineIdTokenLocalListStatusLike;

export type OfflineIdTokenSnapshot =
  | {
      state: "live";
      status: OfflineIdTokenLocalListStatus;
      gateDetail: string;
    }
  | {
      state: "unavailable";
      message: string;
      gateDetail: string;
    };

const STATUS_QUERY = `
  query OperatorOfflineIdTokenLocalListStatus($organizationId: ID!) {
    offlineIdTokenLocalListStatus(organizationId: $organizationId) {
      offlineLocalListMode
      sendLocalListEnabled
      localListSyncAllowed
      offlineIdTokenAuthorizationAllowed
      commercialActivationWired
    }
  }
`;

function parseStatus(value: unknown): OfflineIdTokenLocalListStatus | null {
  if (value === null || typeof value !== "object" || Array.isArray(value)) return null;
  const node = value as Record<string, unknown>;
  if (
    typeof node.offlineLocalListMode !== "string" ||
    typeof node.sendLocalListEnabled !== "boolean" ||
    typeof node.localListSyncAllowed !== "boolean" ||
    typeof node.offlineIdTokenAuthorizationAllowed !== "boolean" ||
    typeof node.commercialActivationWired !== "boolean"
  ) {
    return null;
  }
  return {
    offlineLocalListMode: node.offlineLocalListMode,
    sendLocalListEnabled: node.sendLocalListEnabled,
    localListSyncAllowed: node.localListSyncAllowed,
    offlineIdTokenAuthorizationAllowed: node.offlineIdTokenAuthorizationAllowed,
    commercialActivationWired: node.commercialActivationWired,
  };
}

/**
 * Loads AUTH-02 offline local-list gate from Station GraphQL.
 */
export async function getOfflineIdTokenSnapshot(
  organizationId?: string | null,
): Promise<OfflineIdTokenSnapshot> {
  const withheld = interpretOfflineIdTokenStatus(null);
  const org = typeof organizationId === "string" ? organizationId.trim() : "";
  if (!org) {
    return {
      state: "unavailable",
      message: "Organization context is required to load offline local-list status.",
      gateDetail: withheld.detail,
    };
  }

  const endpoint = process.env.STATION_GRAPHQL_URL;
  if (!endpoint) {
    return {
      state: "unavailable",
      message: "Station API is not configured.",
      gateDetail: withheld.detail,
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
        variables: { organizationId: org },
      }),
      cache: "no-store",
      redirect: "error",
      signal: AbortSignal.timeout(5000),
    });

    if (!response.ok) {
      return {
        state: "unavailable",
        message: "Offline local-list status could not be loaded. Try again shortly.",
        gateDetail: withheld.detail,
      };
    }

    const payload = (await response.json()) as {
      data?: { offlineIdTokenLocalListStatus?: unknown };
      errors?: Array<{ message?: string }>;
    };

    if (Array.isArray(payload.errors) && payload.errors.length > 0) {
      return {
        state: "unavailable",
        message: "Offline local-list status could not be loaded. Try again shortly.",
        gateDetail: withheld.detail,
      };
    }

    const status = parseStatus(payload.data?.offlineIdTokenLocalListStatus);
    if (!status) {
      return {
        state: "unavailable",
        message: "Offline local-list status could not be loaded. Try again shortly.",
        gateDetail: withheld.detail,
      };
    }

    const interpreted = interpretOfflineIdTokenStatus(status);
    return {
      state: "live",
      status: {
        offlineLocalListMode: interpreted.mode,
        sendLocalListEnabled: interpreted.sendLocalListEnabled,
        localListSyncAllowed: interpreted.localListSyncAllowed,
        offlineIdTokenAuthorizationAllowed: interpreted.offlineIdTokenAuthorizationAllowed,
        commercialActivationWired: interpreted.commercialActivationWired,
      },
      gateDetail: interpreted.detail,
    };
  } catch {
    return {
      state: "unavailable",
      message: "Offline local-list status could not be loaded. Try again shortly.",
      gateDetail: withheld.detail,
    };
  }
}
