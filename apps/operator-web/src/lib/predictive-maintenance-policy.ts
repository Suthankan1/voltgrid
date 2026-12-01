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
