/**
 * ENR-01 load management policy.
 * Dynamic remote control stays disabled; static allocation only.
 */

export type DynamicLoadControlMode = "DISABLED";

export const DYNAMIC_LOAD_CONTROL_MODE: DynamicLoadControlMode = "DISABLED";

export function mayDispatchDynamicProfile(): boolean {
  return false;
}

export function remainingAmps(limitAmps: number, allocatedAmps: number): number {
  return Math.max(0, limitAmps - allocatedAmps);
}

export type LoadManagementStatusLike = {
  dynamicControlMode: string;
  dynamicRemoteDispatchAllowed: boolean;
  staticAllocationAllowed: boolean;
};

export type LoadManagementGateInterpretation = {
  dynamicControlMode: DynamicLoadControlMode;
  dynamicRemoteDispatchAllowed: boolean;
  staticAllocationAllowed: boolean;
  detail: string;
};

/**
 * Fail-closed ENR-01 gate interpretation for operator UI.
 * GraphQL ENABLED / dispatch-true echoes still render as DISABLED.
 */
export function interpretLoadManagementStatus(
  status: LoadManagementStatusLike | null | undefined,
): LoadManagementGateInterpretation {
  if (!status) {
    return {
      dynamicControlMode: DYNAMIC_LOAD_CONTROL_MODE,
      dynamicRemoteDispatchAllowed: false,
      staticAllocationAllowed: false,
      detail:
        "Load management gates could not be verified — dynamic SetChargingProfile dispatch stays DISABLED.",
    };
  }

  const reported = status.dynamicControlMode.trim().toUpperCase();
  const suspicious =
    reported !== "DISABLED" || status.dynamicRemoteDispatchAllowed === true;

  return {
    dynamicControlMode: DYNAMIC_LOAD_CONTROL_MODE,
    dynamicRemoteDispatchAllowed: false,
    staticAllocationAllowed: status.staticAllocationAllowed === true,
    detail: suspicious
      ? "DynamicLoadControlMode stays DISABLED — remote SetChargingProfile dispatch remains withheld regardless of GraphQL echoes."
      : "DynamicLoadControlMode is DISABLED. Static import limits and allocations may proceed; dynamic remote dispatch stays withheld.",
  };
}
