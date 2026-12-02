/**
 * INT-04 Plug & Charge readiness policy.
 * Production activation and certificate issuance stay disabled.
 */

export type PlugAndChargeActivationMode = "DISABLED";

export const PLUG_AND_CHARGE_ACTIVATION_MODE: PlugAndChargeActivationMode = "DISABLED";

export function mayActivatePlugAndChargeProduction(): boolean {
  return false;
}

export function mayIssueProductionCertificates(): boolean {
  return false;
}

export function mayAuthorizeLivePlugAndChargeSession(_args: {
  status: string;
  productionActivated: boolean;
}): boolean {
  return false;
}

export function isSandboxVerifiedStatus(status: string): boolean {
  return status === "VERIFIED_SANDBOX";
}

export type PlugAndChargeStatusLike = {
  activationMode: string;
  productionActivationAllowed: boolean;
  productionCertificateIssuanceAllowed: boolean;
  liveSessionAuthorizationAllowed: boolean;
  sandboxRegistrationAllowed: boolean;
};

export type PlugAndChargeGateInterpretation = {
  productionActivationAllowed: boolean;
  productionCertificateIssuanceAllowed: boolean;
  liveSessionAuthorizationAllowed: boolean;
  sandboxRegistrationAllowed: boolean;
  activationModeLabel: PlugAndChargeActivationMode;
  detail: string;
};

/**
 * Fail-closed INT-04 gate interpretation for operator UI.
 * GraphQL ENABLED claims still render as DISABLED.
 */
export function interpretPlugAndChargeStatus(
  status: PlugAndChargeStatusLike | null | undefined,
): PlugAndChargeGateInterpretation {
  if (!status) {
    return {
      productionActivationAllowed: false,
      productionCertificateIssuanceAllowed: false,
      liveSessionAuthorizationAllowed: false,
      sandboxRegistrationAllowed: false,
      activationModeLabel: PLUG_AND_CHARGE_ACTIVATION_MODE,
      detail:
        "Plug & Charge gates could not be verified — production activation, certificate issuance, and live session authorization stay DISABLED.",
    };
  }

  const reported = status.activationMode.trim().toUpperCase();
  const honest =
    reported === "DISABLED" &&
    status.productionActivationAllowed === false &&
    status.productionCertificateIssuanceAllowed === false &&
    status.liveSessionAuthorizationAllowed === false;

  return {
    productionActivationAllowed: false,
    productionCertificateIssuanceAllowed: false,
    liveSessionAuthorizationAllowed: false,
    sandboxRegistrationAllowed: status.sandboxRegistrationAllowed === true,
    activationModeLabel: PLUG_AND_CHARGE_ACTIVATION_MODE,
    detail: honest
      ? `PlugAndChargeActivationMode is DISABLED. Sandbox registration ${
          status.sandboxRegistrationAllowed ? "allowed" : "blocked"
        }; production activation and live session authorization stay withheld.`
      : "PlugAndChargeActivationMode stays DISABLED regardless of GraphQL claims — production activation, certificate issuance, and live sessions withheld.",
  };
}
