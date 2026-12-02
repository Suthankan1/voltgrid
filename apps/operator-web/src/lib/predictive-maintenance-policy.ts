/**
 * OPS-06 predictive maintenance policy.
 * Shadow alerts only; automated shutdown stays disabled.
 */

export type AutomatedShutdownMode = "DISABLED";
export type AnomalyAlertMode = "SHADOW";

export const AUTOMATED_SHUTDOWN_MODE: AutomatedShutdownMode = "DISABLED";
export const ANOMALY_ALERT_MODE: AnomalyAlertMode = "SHADOW";

export function mayAutomateEquipmentShutdown(): boolean {
  return AUTOMATED_SHUTDOWN_MODE !== "DISABLED";
}

export function isOperatorFacingPredictionEnabled(): boolean {
  // Shadow mode: not operator-facing automated predictions.
  return false;
}

export type PredictiveMaintenanceStatusLike = {
  automatedShutdownMode: string;
  automatedShutdownAllowed: boolean;
  alertMode: string;
};

export type PredictiveMaintenanceGateInterpretation = {
  automatedShutdownAllowed: boolean;
  shutdownModeLabel: AutomatedShutdownMode;
  alertModeLabel: AnomalyAlertMode;
  detail: string;
};

/**
 * Fail-closed OPS-06 gate interpretation for operator UI.
 * GraphQL ENABLED / non-SHADOW claims still render as DISABLED / SHADOW.
 */
export function interpretPredictiveMaintenanceStatus(
  status: PredictiveMaintenanceStatusLike | null | undefined,
): PredictiveMaintenanceGateInterpretation {
  if (!status) {
    return {
      automatedShutdownAllowed: false,
      shutdownModeLabel: AUTOMATED_SHUTDOWN_MODE,
      alertModeLabel: ANOMALY_ALERT_MODE,
      detail:
        "Predictive maintenance gates could not be verified — automated shutdown stays DISABLED; alerts remain SHADOW advisory only.",
    };
  }

  const shutdownReported = status.automatedShutdownMode.trim().toUpperCase();
  const alertReported = status.alertMode.trim().toUpperCase();
  const honest =
    shutdownReported === "DISABLED" &&
    status.automatedShutdownAllowed === false &&
    alertReported === "SHADOW";

  if (!honest) {
    return {
      automatedShutdownAllowed: false,
      shutdownModeLabel: AUTOMATED_SHUTDOWN_MODE,
      alertModeLabel: ANOMALY_ALERT_MODE,
      detail:
        "AutomatedShutdownMode stays DISABLED and alerts stay SHADOW — UI withholds automated shutdown / ML prediction claims regardless of GraphQL.",
    };
  }

  return {
    automatedShutdownAllowed: false,
    shutdownModeLabel: AUTOMATED_SHUTDOWN_MODE,
    alertModeLabel: ANOMALY_ALERT_MODE,
    detail:
      "AutomatedShutdownMode is DISABLED. Alerts are SHADOW advisory only; equipment shutdown stays withheld.",
  };
}
