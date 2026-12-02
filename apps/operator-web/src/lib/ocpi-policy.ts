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

export type OcpiStatusLike = {
  activationMode: string;
  targetVersion: string;
  compatVersion: string;
  livePartnerSyncAllowed: boolean;
  sandboxNegotiationAllowed: boolean;
  advertisedModules: string[];
};

export type OcpiGateInterpretation = {
  activationMode: OcpiActivationMode;
  targetVersion: string;
  compatVersion: string;
  livePartnerSyncAllowed: boolean;
  sandboxNegotiationAllowed: boolean;
  advertisedModules: string[];
  detail: string;
};

/**
 * Fail-closed INT-01 activation gates for operator UI.
 * GraphQL ENABLED / live-sync echoes still render as DISABLED / false.
 */
export function interpretOcpiStatus(
  status: OcpiStatusLike | null | undefined,
): OcpiGateInterpretation {
  if (!status) {
    return {
      activationMode: OCPI_ACTIVATION_MODE,
      targetVersion: OCPI_TARGET_VERSION,
      compatVersion: OCPI_COMPAT_VERSION,
      livePartnerSyncAllowed: false,
      sandboxNegotiationAllowed: false,
      advertisedModules: [],
      detail:
        "OCPI gates could not be verified — live partner module sync stays DISABLED; sandbox negotiation only.",
    };
  }

  const reported = status.activationMode.trim().toUpperCase();
  const suspicious = reported !== "DISABLED" || status.livePartnerSyncAllowed === true;

  return {
    activationMode: OCPI_ACTIVATION_MODE,
    targetVersion: OCPI_TARGET_VERSION,
    compatVersion: OCPI_COMPAT_VERSION,
    livePartnerSyncAllowed: false,
    sandboxNegotiationAllowed: status.sandboxNegotiationAllowed === true,
    advertisedModules: Array.isArray(status.advertisedModules)
      ? status.advertisedModules.filter(m => typeof m === "string")
      : [],
    detail: suspicious
      ? "OcpiActivationMode stays DISABLED — live partner sync remains withheld regardless of GraphQL echoes."
      : "OcpiActivationMode is DISABLED. Sandbox credential negotiation may proceed; live partner module sync stays withheld.",
  };
}
