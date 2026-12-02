/**
 * ADM-02 privacy / retention policy.
 * Counsel stays UNVERIFIED_BY_COUNSEL; destructive personal-data purge stays disabled.
 */

export type CounselVerificationMode = "UNVERIFIED_BY_COUNSEL";

export const COUNSEL_VERIFICATION_MODE: CounselVerificationMode = "UNVERIFIED_BY_COUNSEL";

export function mayClaimCounselVerifiedPrivacyPosture(): boolean {
  return COUNSEL_VERIFICATION_MODE !== "UNVERIFIED_BY_COUNSEL";
}

export function mayPurgePersonalData(): boolean {
  return false;
}

export type PrivacyRetentionStatusLike = {
  counselVerificationMode: string;
  destructivePersonalDataPurgeAllowed: boolean;
  dryRunAllowed: boolean;
  inventoryDocumented: boolean;
};

export type PrivacyRetentionGateInterpretation = {
  counselVerificationMode: CounselVerificationMode;
  destructivePersonalDataPurgeAllowed: boolean;
  dryRunAllowed: boolean;
  inventoryDocumented: boolean;
  detail: string;
};

/**
 * Fail-closed ADM-02 privacy gates for operator UI.
 * GraphQL verified/purge-allowed echoes still render as unverified / false.
 */
export function interpretPrivacyRetentionStatus(
  status: PrivacyRetentionStatusLike | null | undefined,
): PrivacyRetentionGateInterpretation {
  if (!status) {
    return {
      counselVerificationMode: COUNSEL_VERIFICATION_MODE,
      destructivePersonalDataPurgeAllowed: false,
      dryRunAllowed: false,
      inventoryDocumented: false,
      detail:
        "Privacy retention gates could not be verified — counsel stays UNVERIFIED_BY_COUNSEL; destructive personal-data purge stays DISABLED.",
    };
  }

  const reported = status.counselVerificationMode.trim().toUpperCase();
  const suspicious =
    reported !== "UNVERIFIED_BY_COUNSEL" ||
    status.destructivePersonalDataPurgeAllowed === true;

  return {
    counselVerificationMode: COUNSEL_VERIFICATION_MODE,
    destructivePersonalDataPurgeAllowed: false,
    dryRunAllowed: status.dryRunAllowed === true,
    inventoryDocumented: status.inventoryDocumented === true,
    detail: suspicious
      ? "Counsel stays UNVERIFIED_BY_COUNSEL — destructive personal-data purge remains DISABLED regardless of GraphQL echoes."
      : "Counsel is UNVERIFIED_BY_COUNSEL. Count-only dry-runs may proceed; destructive personal-data purge stays DISABLED.",
  };
}
