import { getAuthHeaders } from "./auth";
import { isCollectionCursor, readPageInfo, type PageInfo } from "./collection-pagination";

export type AnomalySeverity = "LOW" | "MEDIUM" | "HIGH";
export type AnomalyReviewStatus = "PENDING" | "CONFIRMED" | "REJECTED_FP" | "DISMISSED";

export type PredictiveMaintenanceStatus = {
  automatedShutdownMode: string;
  automatedShutdownAllowed: boolean;
  alertMode: string;
};

export type MaintenanceAnomalyAlert = {
  id: string;
  organizationId: string;
  stationId: string;
  evseId: number | null;
  ruleCode: string;
  severity: AnomalySeverity;
  evidence: string;
  sampleSize: number;
  mode: string;
  reviewStatus: AnomalyReviewStatus;
  createdAt: string;
  reviewedAt: string | null;
  automatedShutdownAllowed: boolean;
};

export type PredictiveMaintenanceSnapshot =
  | {
      state: "live";
      status: PredictiveMaintenanceStatus;
      alerts: MaintenanceAnomalyAlert[];
      nextCursor: string | null;
      limited: boolean;
    }
  | {
      state: "unavailable";
      message: string;
    };

const STATUS = `
  predictiveMaintenanceStatus(organizationId: $organizationId) {
    automatedShutdownMode automatedShutdownAllowed alertMode
  }
`;
const ALERT_FIELDS = `
  id organizationId stationId evseId ruleCode severity evidence sampleSize mode
  reviewStatus createdAt reviewedAt automatedShutdownAllowed
`;
const PAGE_QUERY = `
  query OperatorPredictiveMaintenance($organizationId: String!, $after: String) {
    ${STATUS}
    maintenanceAnomalyAlertConnection(organizationId: $organizationId, first: 20, after: $after) {
      nodes { ${ALERT_FIELDS} }
      pageInfo { hasNextPage endCursor }
    }
  }
`;
const LEGACY_QUERY = `
  query OperatorPredictiveMaintenanceLegacy($organizationId: String!) {
    ${STATUS}
    maintenanceAnomalyAlerts(organizationId: $organizationId) { ${ALERT_FIELDS} }
  }
`;

type MaintenanceResponse = {
  data?: {
    predictiveMaintenanceStatus?: unknown;
    maintenanceAnomalyAlerts?: unknown;
    maintenanceAnomalyAlertConnection?: { nodes?: unknown; pageInfo?: PageInfo };
  };
  errors?: { message?: string; extensions?: { code?: string; classification?: string } }[];
};

const SEVERITIES = new Set<AnomalySeverity>(["LOW", "MEDIUM", "HIGH"]);
const REVIEW_STATUSES = new Set<AnomalyReviewStatus>([
  "PENDING",
  "CONFIRMED",
  "REJECTED_FP",
  "DISMISSED",
]);

export function parsePredictiveMaintenanceStatus(
  value: unknown,
): PredictiveMaintenanceStatus | null {
  if (value === null || typeof value !== "object" || Array.isArray(value)) {
    return null;
  }
  const node = value as Record<string, unknown>;
  if (
    typeof node.automatedShutdownMode !== "string" ||
    typeof node.automatedShutdownAllowed !== "boolean" ||
    typeof node.alertMode !== "string"
  ) {
    return null;
  }
  return {
    automatedShutdownMode: node.automatedShutdownMode,
    automatedShutdownAllowed: node.automatedShutdownAllowed,
    alertMode: node.alertMode,
  };
}

export function parseMaintenanceAnomalyAlert(
  value: unknown,
): MaintenanceAnomalyAlert | null {
  if (value === null || typeof value !== "object" || Array.isArray(value)) {
    return null;
  }
  const node = value as Record<string, unknown>;
  if (
    typeof node.id !== "string" ||
    typeof node.organizationId !== "string" ||
    typeof node.stationId !== "string" ||
    typeof node.ruleCode !== "string" ||
    typeof node.severity !== "string" ||
    !SEVERITIES.has(node.severity as AnomalySeverity) ||
    typeof node.evidence !== "string" ||
    typeof node.sampleSize !== "number" ||
    !Number.isFinite(node.sampleSize) ||
    typeof node.mode !== "string" ||
    typeof node.reviewStatus !== "string" ||
    !REVIEW_STATUSES.has(node.reviewStatus as AnomalyReviewStatus) ||
    typeof node.createdAt !== "string" ||
    typeof node.automatedShutdownAllowed !== "boolean" ||
    !(node.evseId === null || typeof node.evseId === "number") ||
    !(node.reviewedAt === null || typeof node.reviewedAt === "string")
  ) {
    return null;
  }
  return {
    id: node.id,
    organizationId: node.organizationId,
    stationId: node.stationId,
    evseId: node.evseId,
    ruleCode: node.ruleCode,
    severity: node.severity as AnomalySeverity,
    evidence: node.evidence,
    sampleSize: node.sampleSize,
    mode: node.mode,
    reviewStatus: node.reviewStatus as AnomalyReviewStatus,
    createdAt: node.createdAt,
    reviewedAt: node.reviewedAt,
    automatedShutdownAllowed: node.automatedShutdownAllowed,
  };
}

/**
 * Loads OPS-06 predictive maintenance status + shadow anomaly alerts.
 */
export async function getPredictiveMaintenanceSnapshot(
  organizationId?: string | null,
  after?: string | string[],
): Promise<PredictiveMaintenanceSnapshot> {
  const org = organizationId?.trim();
  const endpoint = process.env.OPERATIONS_GRAPHQL_URL;
  const unavailable = (message: string): PredictiveMaintenanceSnapshot => ({ state: "unavailable", message });
  const invalidLink = "This maintenance alert page link is no longer valid. Return to the first page.";
  const loadFailure = "Maintenance anomaly alerts could not be loaded. Try again shortly.";
  if (!org) return unavailable("An active organization is required to load maintenance anomaly alerts.");
  if (!endpoint) return unavailable("Operations API is not configured.");
  if (after !== undefined && !isCollectionCursor(after)) return unavailable(invalidLink);

  try {
    const headers = { "Content-Type": "application/json", ...(await getAuthHeaders()) };
    const request = async (query: string, variables: Record<string, string | null>): Promise<MaintenanceResponse> => {
      const response = await fetch(endpoint, {
        method: "POST",
        headers,
        body: JSON.stringify({ query, variables }),
        cache: "no-store",
        signal: AbortSignal.timeout(5000),
      });
      if (!response.ok) throw new Error(loadFailure);
      return response.json();
    };

    let payload = await request(PAGE_QUERY, { organizationId: org, after: after ?? null });
    let limited = false;
    if (payload.errors?.length) {
      const pagingUnavailable = payload.errors.every(error =>
        error.extensions?.code === "MAINTENANCE_ALERT_CURSOR_UNCONFIGURED" ||
        (error.extensions?.classification === "ValidationError" &&
          error.message?.includes("FieldUndefined@[maintenanceAnomalyAlertConnection]"))
      );
      if (pagingUnavailable && after === undefined) {
        payload = await request(LEGACY_QUERY, { organizationId: org });
        limited = true;
      } else if (pagingUnavailable) {
        return unavailable("Maintenance alert pagination is unavailable. Return to the first page for the oldest alerts.");
      } else if (after && payload.errors.every(error =>
        error.extensions?.code === "BAD_REQUEST" && error.message === "Invalid maintenance alert cursor"
      )) {
        return unavailable(invalidLink);
      }
    }

    if (payload.errors?.length) return unavailable(loadFailure);
    const status = parsePredictiveMaintenanceStatus(payload.data?.predictiveMaintenanceStatus);
    const connection = payload.data?.maintenanceAnomalyAlertConnection;
    const rows = limited ? payload.data?.maintenanceAnomalyAlerts : connection?.nodes;
    if (!status || !Array.isArray(rows) || rows.length > (limited ? 50 : 20)) return unavailable(loadFailure);
    const page = limited ? { nextCursor: null } : readPageInfo(connection?.pageInfo, rows.length, after);
    if (!page) return unavailable(loadFailure);
    const alerts: MaintenanceAnomalyAlert[] = [];
    for (const row of rows) {
      const alert = parseMaintenanceAnomalyAlert(row);
      if (!alert || alert.organizationId !== org) return unavailable(loadFailure);
      alerts.push(alert);
    }
    return { state: "live", status, alerts, limited, nextCursor: page.nextCursor };
  } catch {
    return unavailable(loadFailure);
  }
}
