import { getAuthHeaders } from "./auth";
import {
  DISABLED_STATUS_FRESHNESS_POLICY,
  interpretStatusFreshnessPolicy,
  type StatusFreshnessPolicyLike,
} from "./status-freshness-policy";

export type StatusFreshnessPolicySnapshot =
  | {
      state: "live";
      policy: StatusFreshnessPolicyLike;
    }
  | {
      state: "unavailable" | "missing";
      policy: StatusFreshnessPolicyLike;
      message: string;
    };

const FRESHNESS_POLICY_QUERY = `
  query OperatorConnectorStatusFreshnessPolicy($organizationId: ID!) {
    connectorStatusFreshnessPolicy(organizationId: $organizationId) {
      staleAfterSeconds
      maxFutureSkewSeconds
      commercialActivationWired
      staleCountsAsAvailable
    }
  }
`;

export function parseStatusFreshnessPolicy(
  value: unknown,
): StatusFreshnessPolicyLike | null {
  if (value === null || typeof value !== "object" || Array.isArray(value)) {
    return null;
  }
  const node = value as Record<string, unknown>;
  if (
    typeof node.staleAfterSeconds !== "number" ||
    typeof node.maxFutureSkewSeconds !== "number" ||
    typeof node.commercialActivationWired !== "boolean" ||
    typeof node.staleCountsAsAvailable !== "boolean"
  ) {
    return null;
  }
  return {
    staleAfterSeconds: node.staleAfterSeconds,
    maxFutureSkewSeconds: node.maxFutureSkewSeconds,
    commercialActivationWired: node.commercialActivationWired,
    staleCountsAsAvailable: node.staleCountsAsAvailable,
  };
}

/**
 * Loads CORE-04 `connectorStatusFreshnessPolicy`.
 * Missing organization or malformed payloads stay unavailable (fail-closed).
 */
export async function getConnectorStatusFreshnessPolicy(
  organizationId: string | null | undefined,
): Promise<StatusFreshnessPolicySnapshot> {
  const org = typeof organizationId === "string" ? organizationId.trim() : "";
  if (!org) {
    return {
      state: "missing",
      policy: DISABLED_STATUS_FRESHNESS_POLICY,
      message: "Organization context is required to load connector freshness policy.",
    };
  }

  const endpoint = process.env.STATION_GRAPHQL_URL;
  if (!endpoint) {
    return {
      state: "unavailable",
      policy: DISABLED_STATUS_FRESHNESS_POLICY,
      message: "Station API is not configured.",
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
        query: FRESHNESS_POLICY_QUERY,
        variables: { organizationId: org },
      }),
      cache: "no-store",
      redirect: "error",
      signal: AbortSignal.timeout(5000),
    });

    if (!response.ok) {
      return {
        state: "unavailable",
        policy: DISABLED_STATUS_FRESHNESS_POLICY,
        message: `Station API returned HTTP ${response.status}.`,
      };
    }

    const payload = (await response.json()) as {
      data?: { connectorStatusFreshnessPolicy?: unknown };
      errors?: Array<{ message?: string }>;
    };

    const parsed = parseStatusFreshnessPolicy(
      payload.data?.connectorStatusFreshnessPolicy,
    );
    if (!parsed || (Array.isArray(payload.errors) && payload.errors.length > 0)) {
      return {
        state: "unavailable",
        policy: DISABLED_STATUS_FRESHNESS_POLICY,
        message: "Connector freshness policy could not be loaded.",
      };
    }

    const interpreted = interpretStatusFreshnessPolicy(parsed);
    return {
      state: "live",
      policy: {
        staleAfterSeconds: interpreted.staleAfterSeconds,
        maxFutureSkewSeconds: interpreted.maxFutureSkewSeconds,
        commercialActivationWired: interpreted.commercialActivationWired,
        staleCountsAsAvailable: interpreted.staleCountsAsAvailable,
      },
    };
  } catch {
    return {
      state: "unavailable",
      policy: DISABLED_STATUS_FRESHNESS_POLICY,
      message: "Connector freshness policy could not be loaded.",
    };
  }
}
