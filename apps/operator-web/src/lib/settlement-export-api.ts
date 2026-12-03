import { getAuthHeaders } from "./auth";

export type SettlementExportStatus = {
  roamingExportMode: string;
  roamingExportEnabled: boolean;
  maxExportRows: number;
};

export type SettlementExportSnapshot =
  | {
      state: "live";
      status: SettlementExportStatus;
    }
  | {
      state: "unavailable";
      message: string;
    };

const SETTLEMENT_EXPORT_STATUS_QUERY = `
  query OperatorSettlementExportStatus($organizationId: ID!) {
    settlementExportStatus(organizationId: $organizationId) {
      roamingExportMode
      roamingExportEnabled
      maxExportRows
    }
  }
`;

export function parseSettlementExportStatus(value: unknown): SettlementExportStatus | null {
  if (value === null || typeof value !== "object" || Array.isArray(value)) {
    return null;
  }
  const node = value as Record<string, unknown>;
  if (
    typeof node.roamingExportMode !== "string" ||
    typeof node.roamingExportEnabled !== "boolean" ||
    typeof node.maxExportRows !== "number" ||
    !Number.isFinite(node.maxExportRows)
  ) {
    return null;
  }
  return {
    roamingExportMode: node.roamingExportMode,
    roamingExportEnabled: node.roamingExportEnabled,
    maxExportRows: node.maxExportRows,
  };
}

/**
 * Loads ADM-05 settlement export status from Station Service.
 */
export async function getSettlementExportSnapshot(
  organizationId?: string | null,
): Promise<SettlementExportSnapshot> {
  const org = organizationId?.trim() || "";
  if (!org) {
    return {
      state: "unavailable",
      message: "Organization context is required to load settlement export status.",
    };
  }

  const endpoint = process.env.STATION_GRAPHQL_URL;
  if (!endpoint) {
    return {
      state: "unavailable",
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
        query: SETTLEMENT_EXPORT_STATUS_QUERY,
        variables: { organizationId: org },
      }),
      cache: "no-store",
      redirect: "error",
      signal: AbortSignal.timeout(5000),
    });

    if (!response.ok) {
      return {
        state: "unavailable",
        message: "Settlement export status could not be loaded. Try again shortly.",
      };
    }

    const payload = (await response.json()) as {
      data?: { settlementExportStatus?: unknown };
      errors?: Array<{ message?: string }>;
    };

    if (Array.isArray(payload.errors) && payload.errors.length > 0) {
      return {
        state: "unavailable",
        message: "Settlement export status could not be loaded. Try again shortly.",
      };
    }

    const status = parseSettlementExportStatus(payload.data?.settlementExportStatus);
    if (!status) {
      return {
        state: "unavailable",
        message: "Settlement export status could not be loaded. Try again shortly.",
      };
    }

    return { state: "live", status };
  } catch {
    return {
      state: "unavailable",
      message: "Settlement export status could not be loaded. Try again shortly.",
    };
  }
}
