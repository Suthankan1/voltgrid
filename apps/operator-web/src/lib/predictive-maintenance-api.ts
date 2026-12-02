import { getAuthHeaders } from "./auth";

export type AnomalySeverity = "LOW" | "MEDIUM" | "HIGH";
export type AnomalyReviewStatus = "PENDING" | "CONFIRMED" | "REJECTED_FP";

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
    }
  | {
      state: "unavailable";
      message: string;
    };

const PREDICTIVE_MAINTENANCE_QUERY = `
  query OperatorPredictiveMaintenance($organizationId: String) {
    predictiveMaintenanceStatus(organizationId: $organizationId) {
      automatedShutdownMode
      automatedShutdownAllowed
      alertMode
    }
    maintenanceAnomalyAlerts(organizationId: $organizationId) {
      id
      organizationId
      stationId
      evseId
      ruleCode
      severity
      evidence
      sampleSize
      mode
      reviewStatus
      createdAt
      reviewedAt
      automatedShutdownAllowed
    }
  }
`;

const SEVERITIES = new Set<AnomalySeverity>(["LOW", "MEDIUM", "HIGH"]);
const REVIEW_STATUSES = new Set<AnomalyReviewStatus>([
  "PENDING",
  "CONFIRMED",
  "REJECTED_FP",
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
): Promise<PredictiveMaintenanceSnapshot> {
  const endpoint = process.env.OPERATIONS_GRAPHQL_URL;
  if (!endpoint) {
    return {
      state: "unavailable",
      message: "Operations API is not configured.",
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
        query: PREDICTIVE_MAINTENANCE_QUERY,
        variables: { organizationId: organizationId ?? null },
      }),
      cache: "no-store",
      signal: AbortSignal.timeout(5000),
    });

    if (!response.ok) {
      return {
        state: "unavailable",
        message: "Maintenance anomaly alerts could not be loaded. Try again shortly.",
      };
    }

    const payload = (await response.json()) as {
      data?: {
        predictiveMaintenanceStatus?: unknown;
        maintenanceAnomalyAlerts?: unknown;
      };
      errors?: Array<{ message?: string }>;
    };

    if (Array.isArray(payload.errors) && payload.errors.length > 0) {
      return {
        state: "unavailable",
        message: "Maintenance anomaly alerts could not be loaded. Try again shortly.",
      };
    }

    const status = parsePredictiveMaintenanceStatus(payload.data?.predictiveMaintenanceStatus);
    if (!status || !Array.isArray(payload.data?.maintenanceAnomalyAlerts)) {
      return {
        state: "unavailable",
        message: "Maintenance anomaly alerts could not be loaded. Try again shortly.",
      };
    }

    const alerts: MaintenanceAnomalyAlert[] = [];
    for (const raw of payload.data.maintenanceAnomalyAlerts) {
      const parsed = parseMaintenanceAnomalyAlert(raw);
      if (!parsed) {
        return {
          state: "unavailable",
          message: "Maintenance anomaly alerts could not be loaded. Try again shortly.",
        };
      }
      alerts.push(parsed);
    }

    return { state: "live", status, alerts };
  } catch {
    return {
      state: "unavailable",
      message: "Maintenance anomaly alerts could not be loaded. Try again shortly.",
    };
  }
}
