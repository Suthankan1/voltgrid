/**
 * INT-01 OCPI readiness policy.
 * Live partner module sync stays disabled.
 */

export type OcpiActivationMode = "DISABLED";

export const OCPI_ACTIVATION_MODE: OcpiActivationMode = "DISABLED";
export const OCPI_TARGET_VERSION = "2.3";
export const OCPI_COMPAT_VERSION = "2.2.1";

export function maySyncLiveOcpiPartnerData(): boolean {
  return OCPI_ACTIVATION_MODE !== "DISABLED";
}

export function mayEnableLiveOcpiModule(_module: string): boolean {
  return false;
}
