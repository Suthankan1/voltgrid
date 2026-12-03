import { getAuthHeaders } from "./auth";
import type { CorporateAllowanceStatusLike } from "./corporate-allowance-policy";

export type FleetAllowanceRule = {
  id: string;
  organizationId: string;
  fleetId: string;
  version: number;
  currency: string;
  periodTimezone: string;
  periodStart: string;
  periodEnd: string;
  budgetMinor: number;
  scopeType: string;
  scopeId: string | null;
  status: string;
  createdAt: string;
};

export type CorporateAllowanceSnapshot =
  | {
      state: "live";
      status: CorporateAllowanceStatusLike;
      rules: FleetAllowanceRule[];
      fleetId: string | null;
    }
  | {
      state: "unavailable";
      message: string;
    };

const ALLOWANCE_STATUS_QUERY = `
  query OperatorCorporateAllowanceStatus($organizationId: ID!) {
    corporateAllowanceStatus(organizationId: $organizationId) {
      settlementMode
      settlementEnabled
    }
  }
`;

const ALLOWANCE_RULES_QUERY = `
  query OperatorFleetAllowanceRules($organizationId: ID!, $fleetId: ID!) {
    corporateAllowanceStatus(organizationId: $organizationId) {
      settlementMode
      settlementEnabled
    }
    fleetAllowanceRules(organizationId: $organizationId, fleetId: $fleetId) {
      id
      organizationId
      fleetId
      version
      currency
      periodTimezone
      periodStart
      periodEnd
      budgetMinor
      scopeType
      scopeId
      status
      createdAt
    }
  }
`;

export function parseCorporateAllowanceStatus(
  value: unknown,
): CorporateAllowanceStatusLike | null {
  if (value === null || typeof value !== "object" || Array.isArray(value)) {
    return null;
  }
  const node = value as Record<string, unknown>;
  if (typeof node.settlementMode !== "string" || typeof node.settlementEnabled !== "boolean") {
    return null;
  }
  return {
    settlementMode: node.settlementMode,
    settlementEnabled: node.settlementEnabled,
  };
}

export function parseFleetAllowanceRule(value: unknown): FleetAllowanceRule | null {
  if (value === null || typeof value !== "object" || Array.isArray(value)) {
    return null;
  }
  const node = value as Record<string, unknown>;
  if (
    typeof node.id !== "string" ||
    typeof node.organizationId !== "string" ||
    typeof node.fleetId !== "string" ||
    typeof node.version !== "number" ||
    typeof node.currency !== "string" ||
    typeof node.periodTimezone !== "string" ||
    typeof node.periodStart !== "string" ||
    typeof node.periodEnd !== "string" ||
    typeof node.budgetMinor !== "number" ||
    typeof node.scopeType !== "string" ||
    typeof node.status !== "string" ||
    typeof node.createdAt !== "string" ||
    !(node.scopeId === null || typeof node.scopeId === "string")
  ) {
    return null;
  }
  return {
    id: node.id,
    organizationId: node.organizationId,
    fleetId: node.fleetId,
    version: node.version,
    currency: node.currency,
    periodTimezone: node.periodTimezone,
    periodStart: node.periodStart,
    periodEnd: node.periodEnd,
    budgetMinor: node.budgetMinor,
    scopeType: node.scopeType,
    scopeId: node.scopeId,
    status: node.status,
    createdAt: node.createdAt,
  };
}

/**
 * Loads FLT-02 corporate allowance status + optional fleet rules.
 * Missing organization/fleet or malformed payloads stay unavailable.
 */
export async function getCorporateAllowanceSnapshot(input: {
  organizationId: string | null | undefined;
  fleetId?: string | null;
}): Promise<CorporateAllowanceSnapshot> {
  const endpoint = process.env.STATION_GRAPHQL_URL;
  if (!endpoint) {
    return { state: "unavailable", message: "Station API is not configured." };
  }
  if (!input.organizationId) {
    return {
      state: "unavailable",
      message: "Active organization is required to load corporate allowances.",
    };
  }

  const fleetId = input.fleetId?.trim() || "";
  const includeRules = fleetId.length > 0;

  try {
    const response = await fetch(endpoint, {
      method: "POST",
      headers: {
        "Content-Type": "application/json",
        ...(await getAuthHeaders()),
      },
      body: JSON.stringify({
        query: includeRules ? ALLOWANCE_RULES_QUERY : ALLOWANCE_STATUS_QUERY,
        variables: includeRules
          ? { organizationId: input.organizationId, fleetId }
          : { organizationId: input.organizationId },
      }),
      cache: "no-store",
      redirect: "error",
      signal: AbortSignal.timeout(5000),
    });

    if (!response.ok) {
      return {
        state: "unavailable",
        message: "Corporate allowance data could not be loaded. Try again shortly.",
      };
    }

    const payload = (await response.json()) as {
      data?: {
        corporateAllowanceStatus?: unknown;
        fleetAllowanceRules?: unknown;
      };
      errors?: Array<{ message?: string }>;
    };

    if (Array.isArray(payload.errors) && payload.errors.length > 0) {
      return {
        state: "unavailable",
        message: "Corporate allowance data could not be loaded. Try again shortly.",
      };
    }

    const status = parseCorporateAllowanceStatus(payload.data?.corporateAllowanceStatus);
    if (!status) {
      return {
        state: "unavailable",
        message: "Corporate allowance data could not be loaded. Try again shortly.",
      };
    }

    if (!includeRules) {
      return { state: "live", status, rules: [], fleetId: null };
    }

    if (!Array.isArray(payload.data?.fleetAllowanceRules)) {
      return {
        state: "unavailable",
        message: "Corporate allowance data could not be loaded. Try again shortly.",
      };
    }

    const rules: FleetAllowanceRule[] = [];
    for (const raw of payload.data.fleetAllowanceRules) {
      const parsed = parseFleetAllowanceRule(raw);
      if (!parsed) {
        return {
          state: "unavailable",
          message: "Corporate allowance data could not be loaded. Try again shortly.",
        };
      }
      rules.push(parsed);
    }

    return { state: "live", status, rules, fleetId };
  } catch {
    return {
      state: "unavailable",
      message: "Corporate allowance data could not be loaded. Try again shortly.",
    };
  }
}
