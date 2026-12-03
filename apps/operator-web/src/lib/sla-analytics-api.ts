import { loadOperationsCollectionPage } from "./operations-collection-page";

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
      limited: boolean;
      nextCursor: string | null;
    }
  | {
      state: "unavailable";
      message: string;
    };

const STATUS = `
  slaAnalyticsStatus(organizationId: $organizationId) {
    publicUptimeClaimMode publicUptimeClaimAllowed zeroDenominatorCountsAsPerfect
  }
`;
const METRIC_FIELDS = `
  id organizationId windowId metricType numerator denominator ratioBps sampleSize
  insufficientData provenance computedAt publicUptimeClaimAllowed
`;
const PAGE_QUERY = `
  query OperatorSlaAnalytics($organizationId: String!, $after: String) {
    ${STATUS}
    slaMetricConnection(organizationId: $organizationId, first: 20, after: $after) {
      nodes { ${METRIC_FIELDS} }
      pageInfo { hasNextPage endCursor }
    }
  }
`;
const LEGACY_QUERY = `
  query OperatorSlaAnalyticsLegacy($organizationId: String!) {
    ${STATUS}
    slaMetrics(organizationId: $organizationId) { ${METRIC_FIELDS} }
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
    (node.denominator === 0 && (node.ratioBps !== null || !node.insufficientData)) ||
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

const COLLECTION = {
  query: PAGE_QUERY,
  legacyQuery: LEGACY_QUERY,
  field: "slaMetricConnection",
  legacyField: "slaMetrics",
  missingKeyCode: "SLA_METRIC_CURSOR_UNCONFIGURED",
  invalidCursorMessage: "Invalid sla metric cursor",
};

export async function getSlaAnalyticsSnapshot(
  organizationId?: string | null,
  after?: string | string[],
): Promise<SlaAnalyticsSnapshot> {
  const page = await loadOperationsCollectionPage(COLLECTION, organizationId, after);
  const loadFailure = "SLA analytics could not be loaded. Try again shortly.";
  if (page.state !== "live") {
    const messages = {
      "missing-organization": "An active organization is required to load SLA metrics.",
      "missing-endpoint": "Operations API is not configured.",
      "invalid-link": "This SLA metric page link is no longer valid. Return to the first page.",
      "pagination-unavailable": "SLA metric pagination is unavailable. Return to the first page for the earliest computations.",
      unavailable: loadFailure,
    };
    return { state: "unavailable", message: messages[page.state] };
  }
  const status = parseSlaAnalyticsStatus(page.data.slaAnalyticsStatus);
  if (!status) return { state: "unavailable", message: loadFailure };
  const metrics: SlaMetricSnapshot[] = [];
  for (const row of page.rows) {
    const parsed = parseSlaMetricSnapshot(row);
    if (!parsed || parsed.organizationId !== page.organizationId) return { state: "unavailable", message: loadFailure };
    metrics.push(parsed);
  }
  return { state: "live", status, metrics, limited: page.limited, nextCursor: page.nextCursor };
}
