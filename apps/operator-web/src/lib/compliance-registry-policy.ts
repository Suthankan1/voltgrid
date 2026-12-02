/**
 * ADM-01 compliance registry policy.
 * Counsel sources stay unverified by default; commercial activation stays withheld.
 */

export type CounselVerificationMode = "UNVERIFIED_BY_DEFAULT";

export const COUNSEL_VERIFICATION_MODE: CounselVerificationMode = "UNVERIFIED_BY_DEFAULT";

export function mayClaimCounselVerifiedSources(): boolean {
  return COUNSEL_VERIFICATION_MODE !== "UNVERIFIED_BY_DEFAULT";
}

export function mayAllowCommercialActivationByDefault(): boolean {
  return false;
}

export type ComplianceRegistryStatusLike = {
  counselVerificationMode: string;
  counselVerifiedSourcesPresent: boolean;
  commercialActivationAllowedByDefault: boolean;
  registryReadsAllowed: boolean;
};

export type ComplianceRegistryGateInterpretation = {
  counselVerificationMode: CounselVerificationMode;
  counselVerifiedSourcesPresent: boolean;
  commercialActivationAllowedByDefault: boolean;
  registryReadsAllowed: boolean;
  detail: string;
};

/**
 * Fail-closed ADM-01 counsel/activation gates for operator UI.
 * GraphQL verified/allowed echoes still render as unverified / not allowed.
 */
export function interpretComplianceRegistryStatus(
  status: ComplianceRegistryStatusLike | null | undefined,
): ComplianceRegistryGateInterpretation {
  if (!status) {
    return {
      counselVerificationMode: COUNSEL_VERIFICATION_MODE,
      counselVerifiedSourcesPresent: false,
      commercialActivationAllowedByDefault: false,
      registryReadsAllowed: false,
      detail:
        "Compliance registry gates could not be verified — counsel sources stay UNVERIFIED_BY_DEFAULT; commercial activation stays withheld.",
    };
  }

  const reported = status.counselVerificationMode.trim().toUpperCase();
  const suspicious =
    reported !== "UNVERIFIED_BY_DEFAULT" ||
    status.counselVerifiedSourcesPresent === true ||
    status.commercialActivationAllowedByDefault === true;

  return {
    counselVerificationMode: COUNSEL_VERIFICATION_MODE,
    counselVerifiedSourcesPresent: false,
    commercialActivationAllowedByDefault: false,
    registryReadsAllowed: status.registryReadsAllowed === true,
    detail: suspicious
      ? "Counsel verification stays UNVERIFIED_BY_DEFAULT — commercial activation remains withheld regardless of GraphQL echoes."
      : "Counsel sources are UNVERIFIED_BY_DEFAULT. Registry reads may proceed; commercial activation stays withheld until counsel verification.",
  };
}
