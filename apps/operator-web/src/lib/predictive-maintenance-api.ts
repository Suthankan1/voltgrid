import { loadOperationsCollectionPage } from "./operations-collection-page";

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

const COLLECTION = {
  query: PAGE_QUERY,
  legacyQuery: LEGACY_QUERY,
  field: "maintenanceAnomalyAlertConnection",
  legacyField: "maintenanceAnomalyAlerts",
  missingKeyCode: "MAINTENANCE_ALERT_CURSOR_UNCONFIGURED",
  invalidCursorMessage: "Invalid maintenance alert cursor",
};

export async function getPredictiveMaintenanceSnapshot(
  organizationId?: string | null,
  after?: string | string[],
): Promise<PredictiveMaintenanceSnapshot> {
  const page = await loadOperationsCollectionPage(COLLECTION, organizationId, after);
  const loadFailure = "Maintenance anomaly alerts could not be loaded. Try again shortly.";
  if (page.state !== "live") {
    const messages = {
      "missing-organization": "An active organization is required to load maintenance anomaly alerts.",
      "missing-endpoint": "Operations API is not configured.",
      "invalid-link": "This maintenance alert page link is no longer valid. Return to the first page.",
      "pagination-unavailable": "Maintenance alert pagination is unavailable. Return to the first page for the oldest alerts.",
      unavailable: loadFailure,
    };
    return { state: "unavailable", message: messages[page.state] };
  }
  const status = parsePredictiveMaintenanceStatus(page.data.predictiveMaintenanceStatus);
  if (!status) return { state: "unavailable", message: loadFailure };
  const alerts: MaintenanceAnomalyAlert[] = [];
  for (const row of page.rows) {
    const parsed = parseMaintenanceAnomalyAlert(row);
    if (!parsed || parsed.organizationId !== page.organizationId) return { state: "unavailable", message: loadFailure };
    alerts.push(parsed);
  }
  return { state: "live", status, alerts, limited: page.limited, nextCursor: page.nextCursor };
}
