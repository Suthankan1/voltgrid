import { getAuthHeaders } from "./auth";
import type { TariffVersionLike } from "./tariff-policy";

export type TariffSnapshot =
  | {
      state: "live";
      versions: TariffVersionLike[];
    }
  | {
      state: "unavailable";
      message: string;
    };

const VERSIONS_QUERY = `
  query OperatorTariffVersions($organizationId: ID!) {
    tariffVersions(organizationId: $organizationId) {
      id
      organizationId
      siteId
      stationId
      evseId
      scope
      version
      currency
      timezone
      roundingPolicy
      effectiveFrom
      effectiveTo
      status
      components {
        type
        unitPriceLkr
        taxBps
      }
    }
  }
`;

export function parseTariffVersion(value: unknown): TariffVersionLike | null {
  if (value === null || typeof value !== "object" || Array.isArray(value)) {
    return null;
  }
  const node = value as Record<string, unknown>;
  if (
    typeof node.id !== "string" ||
    typeof node.organizationId !== "string" ||
    typeof node.scope !== "string" ||
    typeof node.version !== "number" ||
    typeof node.currency !== "string" ||
    typeof node.timezone !== "string" ||
    typeof node.roundingPolicy !== "string" ||
    typeof node.effectiveFrom !== "string" ||
    typeof node.status !== "string" ||
    !(node.siteId === null || typeof node.siteId === "string") ||
    !(node.stationId === null || typeof node.stationId === "string") ||
    !(node.evseId === null || typeof node.evseId === "number") ||
    !(node.effectiveTo === null || typeof node.effectiveTo === "string") ||
    !Array.isArray(node.components)
  ) {
    return null;
  }

  const components: TariffVersionLike["components"] = [];
  for (const raw of node.components) {
    if (raw === null || typeof raw !== "object" || Array.isArray(raw)) {
      return null;
    }
    const c = raw as Record<string, unknown>;
    if (
      typeof c.type !== "string" ||
      typeof c.unitPriceLkr !== "number" ||
      !(c.taxBps === null || typeof c.taxBps === "number")
    ) {
      return null;
    }
    components.push({
      type: c.type,
      unitPriceLkr: c.unitPriceLkr,
      taxBps: c.taxBps,
    });
  }

  return {
    id: node.id,
    organizationId: node.organizationId,
    siteId: node.siteId,
    stationId: node.stationId,
    evseId: node.evseId,
    scope: node.scope,
    version: node.version,
    currency: node.currency,
    timezone: node.timezone,
    roundingPolicy: node.roundingPolicy,
    effectiveFrom: node.effectiveFrom,
    effectiveTo: node.effectiveTo,
    status: node.status,
    components,
  };
}

/**
 * Loads PAY-01 tariff versions.
 * Missing organization or malformed payloads stay unavailable.
 */
export async function getTariffSnapshot(
  organizationId: string | null | undefined,
): Promise<TariffSnapshot> {
  const endpoint = process.env.STATION_GRAPHQL_URL;
  if (!endpoint) {
    return { state: "unavailable", message: "Station API is not configured." };
  }
  if (!organizationId) {
    return {
      state: "unavailable",
      message: "Active organization is required to load tariff versions.",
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
        query: VERSIONS_QUERY,
        variables: { organizationId },
      }),
      cache: "no-store",
      redirect: "error",
      signal: AbortSignal.timeout(5000),
    });

    if (!response.ok) {
      return {
        state: "unavailable",
        message: "Tariff versions could not be loaded. Try again shortly.",
      };
    }

    const payload = (await response.json()) as {
      data?: { tariffVersions?: unknown };
      errors?: Array<{ message?: string }>;
    };

    if (Array.isArray(payload.errors) && payload.errors.length > 0) {
      return {
        state: "unavailable",
        message: "Tariff versions could not be loaded. Try again shortly.",
      };
    }

    if (!Array.isArray(payload.data?.tariffVersions)) {
      return {
        state: "unavailable",
        message: "Tariff versions could not be loaded. Try again shortly.",
      };
    }

    const versions: TariffVersionLike[] = [];
    for (const raw of payload.data.tariffVersions) {
      const parsed = parseTariffVersion(raw);
      if (!parsed) {
        return {
          state: "unavailable",
          message: "Tariff versions could not be loaded. Try again shortly.",
        };
      }
      versions.push(parsed);
    }

    return { state: "live", versions };
  } catch {
    return {
      state: "unavailable",
      message: "Tariff versions could not be loaded. Try again shortly.",
    };
  }
}
