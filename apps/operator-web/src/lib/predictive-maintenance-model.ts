import type {
  MaintenanceAnomalyAlert,
  PredictiveMaintenanceSnapshot,
} from "./predictive-maintenance-api";
import {
  interpretPredictiveMaintenanceStatus,
  type PredictiveMaintenanceGateInterpretation,
} from "./predictive-maintenance-policy";

export type PredictiveMaintenanceAvailability = "live" | "unavailable" | "empty";

export type MaintenanceAnomalyPresentation = {
  id: string;
  stationId: string;
  evseId: number | null;
  ruleCode: string;
  severity: MaintenanceAnomalyAlert["severity"];
  evidence: string;
  sampleSize: number;
  mode: string;
  reviewStatus: MaintenanceAnomalyAlert["reviewStatus"];
  createdAt: string;
  automatedShutdownAllowed: boolean;
  shutdownClaimHonest: boolean;
  alertModeHonest: boolean;
};

export type PredictiveMaintenancePresentationModel = {
  availability: PredictiveMaintenanceAvailability;
  errorMessage: string | null;
  gate: PredictiveMaintenanceGateInterpretation;
  pendingCount: number | null;
  items: MaintenanceAnomalyPresentation[];
};

function toItem(alert: MaintenanceAnomalyAlert): MaintenanceAnomalyPresentation {
  return {
    id: alert.id,
    stationId: alert.stationId,
    evseId: alert.evseId,
    ruleCode: alert.ruleCode,
    severity: alert.severity,
    evidence: alert.evidence,
    sampleSize: alert.sampleSize,
    mode: alert.mode,
    reviewStatus: alert.reviewStatus,
    createdAt: alert.createdAt,
    automatedShutdownAllowed: false,
    shutdownClaimHonest: alert.automatedShutdownAllowed === false,
    alertModeHonest: alert.mode.trim().toUpperCase() === "SHADOW",
  };
}

/**
 * Builds OPS-06 shadow anomaly presentation without enabling automated shutdown.
 */
export function buildPredictiveMaintenanceModel(
  snapshot: PredictiveMaintenanceSnapshot,
): PredictiveMaintenancePresentationModel {
  if (snapshot.state === "unavailable") {
    return {
      availability: "unavailable",
      errorMessage: snapshot.message,
      gate: interpretPredictiveMaintenanceStatus(null),
      pendingCount: null,
      items: [],
    };
  }

  const gate = interpretPredictiveMaintenanceStatus(snapshot.status);
  if (snapshot.alerts.length === 0) {
    return {
      availability: "empty",
      errorMessage: null,
      gate,
      pendingCount: 0,
      items: [],
    };
  }

  return {
    availability: "live",
    errorMessage: null,
    gate,
    pendingCount: snapshot.alerts.filter((a) => a.reviewStatus === "PENDING").length,
    items: snapshot.alerts.map(toItem),
  };
}
