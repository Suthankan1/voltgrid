/**
 * INT-04 Plug & Charge readiness policy.
 * Production activation and certificate issuance stay disabled.
 */

export type PlugAndChargeActivationMode = "DISABLED";

export const PLUG_AND_CHARGE_ACTIVATION_MODE: PlugAndChargeActivationMode = "DISABLED";

export function mayActivatePlugAndChargeProduction(): boolean {
  return PLUG_AND_CHARGE_ACTIVATION_MODE !== "DISABLED";
}

export function mayIssueProductionCertificates(): boolean {
  return false;
}

export function mayAuthorizeLivePlugAndChargeSession(args: {
  status: string;
  productionActivated: boolean;
}): boolean {
  return false;
}

export function isSandboxVerifiedStatus(status: string): boolean {
  return status === "VERIFIED_SANDBOX";
}
