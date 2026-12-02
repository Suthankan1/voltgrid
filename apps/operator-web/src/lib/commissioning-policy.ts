/**
 * HOST-02 commissioning policy.
 * CommercialActivationGate stays unwired; no physical installation claims.
 */

export type CommercialActivationWireState = false;

export const COMMERCIAL_ACTIVATION_WIRED: CommercialActivationWireState = false;

export function mayClaimCommercialActivationWired(): boolean {
  // Literal false constant — CommercialActivationGate stays unwired.
  return Boolean(COMMERCIAL_ACTIVATION_WIRED);
}

export function mayClaimPhysicalInstallationComplete(): boolean {
  return false;
}

export type CommissioningActivationLike = {
  allowed: boolean;
  reasonCode: string;
  detail: string | null;
  commercialActivationWired: boolean;
};

export type CommissioningGateInterpretation = {
  commercialActivationWired: boolean;
  physicalInstallationClaimed: boolean;
  commercialModeLabel: "UNWIRED";
  detail: string;
};

/**
 * Fail-closed HOST-02 interpretation for operator UI.
 * GraphQL commercialActivationWired=true still renders UNWIRED.
 */
export function interpretCommissioningActivation(
  status: CommissioningActivationLike | null | undefined,
): CommissioningGateInterpretation {
  if (!status) {
    return {
      commercialActivationWired: false,
      physicalInstallationClaimed: false,
      commercialModeLabel: "UNWIRED",
      detail:
        "Commissioning activation could not be verified — CommercialActivationGate stays unwired; no physical installation claim.",
    };
  }

  return {
    commercialActivationWired: false,
    physicalInstallationClaimed: false,
    commercialModeLabel: "UNWIRED",
    detail: status.commercialActivationWired
      ? "CommercialActivationGate stays unwired regardless of GraphQL claims; UI withholds partner/payment enablement and physical installation claims."
      : `Activation ${status.allowed ? "allowed" : "blocked"} (${status.reasonCode}). CommercialActivationGate unwired; no physical installation claim.`,
  };
}
