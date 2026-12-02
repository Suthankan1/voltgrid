import { getAuthHeaders } from "./auth";

export type SlaAnalyticsStatus = {
  publicUptimeClaimMode: string;
  publicUptimeClaimAllowed: boolean;
  zeroDenominatorCountsAsPerfect: boolean;
};

export type SlaMetricSnapshot = {
  id: string;
  organizationId: string;
  windowId: string;
  metricType: string;
  numerator: number;
  denominator: number;
  ratioBps: number | null;
  sampleSize: number;
  insufficientData: boolean;
  provenance: string;
  computedAt: string;
  publicUptimeClaimAllowed: boolean;
};

export type SlaAnalyticsSnapshot =
  | {
      state: "live";
      status: SlaAnalyticsStatus;
      metrics: SlaMetricSnapshot[];
    }
  | {
      state: "unavailable";
      message: string;
    };

const SLA_ANALYTICS_QUERY = `
  query OperatorSlaAnalytics($organizationId: String) {
    slaAnalyticsStatus(organizationId: $organizationId) {
      publicUptimeClaimMode
      publicUptimeClaimAllowed
      zeroDenominatorCountsAsPerfect
    }
    slaMetrics(organizationId: $organizationId) {
      id
      organizationId
      windowId
      metricType
      numerator
      denominator
      ratioBps
      sampleSize
      insufficientData
      provenance
      computedAt
      publicUptimeClaimAllowed
    }
  }
`;

export function parseSlaAnalyticsStatus(value: unknown): SlaAnalyticsStatus | null {
  if (value === null || typeof value !== "object" || Array.isArray(value)) return null;
  const node = value as Record<string, unknown>;
  if (
    typeof node.publicUptimeClaimMode !== "string" ||
    typeof node.publicUptimeClaimAllowed !== "boolean" ||
    typeof node.zeroDenominatorCountsAsPerfect !== "boolean"
  ) {
    return null;
  }
  return {
    publicUptimeClaimMode: node.publicUptimeClaimMode,
    publicUptimeClaimAllowed: node.publicUptimeClaimAllowed,
    zeroDenominatorCountsAsPerfect: node.zeroDenominatorCountsAsPerfect,
  };
}

export function parseSlaMetricSnapshot(value: unknown): SlaMetricSnapshot | null {
  if (value === null || typeof value !== "object" || Array.isArray(value)) return null;
  const node = value as Record<string, unknown>;
  if (
    typeof node.id !== "string" ||
    typeof node.organizationId !== "string" ||
    typeof node.windowId !== "string" ||
    typeof node.metricType !== "string" ||
    typeof node.numerator !== "number" ||
    typeof node.denominator !== "number" ||
    !(node.ratioBps === null || typeof node.ratioBps === "number") ||
    typeof node.sampleSize !== "number" ||
    typeof node.insufficientData !== "boolean" ||
    typeof node.provenance !== "string" ||
    typeof node.computedAt !== "string" ||
    typeof node.publicUptimeClaimAllowed !== "boolean"
  ) {
    return null;
  }
  return {
    id: node.id,
    organizationId: node.organizationId,
    windowId: node.windowId,
    metricType: node.metricType,
    numerator: node.numerator,
    denominator: node.denominator,
    ratioBps: node.ratioBps,
    sampleSize: node.sampleSize,
    insufficientData: node.insufficientData,
    provenance: node.provenance,
    computedAt: node.computedAt,
    publicUptimeClaimAllowed: node.publicUptimeClaimAllowed,
  };
}

/**
 * Loads OPS-04 SLA status + metric snapshots from Operations Service.
 */
export async function getSlaAnalyticsSnapshot(
  organizationId?: string | null,
): Promise<SlaAnalyticsSnapshot> {
  const endpoint = process.env.OPERATIONS_GRAPHQL_URL;
  if (!endpoint) {
    return { state: "unavailable", message: "Operations API is not configured." };
  }

  try {
    const response = await fetch(endpoint, {
      method: "POST",
      headers: {
        "Content-Type": "application/json",
        ...(await getAuthHeaders()),
      },
      body: JSON.stringify({
        query: SLA_ANALYTICS_QUERY,
        variables: { organizationId: organizationId ?? null },
      }),
      cache: "no-store",
      signal: AbortSignal.timeout(5000),
    });

    if (!response.ok) {
      return {
        state: "unavailable",
        message: "SLA analytics could not be loaded. Try again shortly.",
      };
    }

    const payload = (await response.json()) as {
      data?: { slaAnalyticsStatus?: unknown; slaMetrics?: unknown };
      errors?: Array<{ message?: string }>;
    };

    if (Array.isArray(payload.errors) && payload.errors.length > 0) {
      return {
        state: "unavailable",
        message: "SLA analytics could not be loaded. Try again shortly.",
      };
    }

    const status = parseSlaAnalyticsStatus(payload.data?.slaAnalyticsStatus);
    if (!status || !Array.isArray(payload.data?.slaMetrics)) {
      return {
        state: "unavailable",
        message: "SLA analytics could not be loaded. Try again shortly.",
      };
    }

    const metrics: SlaMetricSnapshot[] = [];
    for (const raw of payload.data.slaMetrics) {
      const parsed = parseSlaMetricSnapshot(raw);
      if (!parsed) {
        return {
          state: "unavailable",
          message: "SLA analytics could not be loaded. Try again shortly.",
        };
      }
      metrics.push(parsed);
    }

    return { state: "live", status, metrics };
  } catch {
    return {
      state: "unavailable",
      message: "SLA analytics could not be loaded. Try again shortly.",
    };
  }
}
