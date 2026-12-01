/**
 * ENR-01 load management policy.
 * Dynamic remote control stays disabled; static allocation only.
 */

export type DynamicLoadControlMode = "DISABLED";

export const DYNAMIC_LOAD_CONTROL_MODE: DynamicLoadControlMode = "DISABLED";

export function mayDispatchDynamicProfile(): boolean {
  return DYNAMIC_LOAD_CONTROL_MODE !== "DISABLED";
}

export function remainingAmps(limitAmps: number, allocatedAmps: number): number {
  return Math.max(0, limitAmps - allocatedAmps);
}
