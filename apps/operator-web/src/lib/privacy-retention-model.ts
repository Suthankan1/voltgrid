import type {
  PrivacyRetentionDryRun,
  PrivacyRetentionSnapshot,
} from "./privacy-retention-api";
import {
  interpretPrivacyRetentionStatus,
  mayPurgePersonalData,
  type PrivacyRetentionGateInterpretation,
} from "./privacy-retention-policy";

export type PrivacyRetentionAvailability = "live" | "unavailable";

export type PrivacyRetentionDryRunPresentation = {
  dataset: string;
  retentionWindowHours: number;
  candidateCount: number;
  rowsDeletedClaim: boolean;
  rowsDeletedHonest: boolean;
  note: string;
};

export type PrivacyRetentionPresentationModel = {
  availability: PrivacyRetentionAvailability;
  errorMessage: string | null;
  gate: PrivacyRetentionGateInterpretation;
  dryRun: PrivacyRetentionDryRunPresentation | null;
};

function toDryRun(dryRun: PrivacyRetentionDryRun): PrivacyRetentionDryRunPresentation {
  return {
    dataset: dryRun.dataset,
    retentionWindowHours: dryRun.retentionWindowHours,
    candidateCount: dryRun.candidateCount,
    rowsDeletedClaim: dryRun.rowsDeleted,
    // Fail-closed: UI never treats purge/delete claims as honest.
    rowsDeletedHonest: mayPurgePersonalData() && dryRun.rowsDeleted,
    note: dryRun.note,
  };
}

/**
 * Builds ADM-02 privacy retention presentation without inventing counsel
 * verification or destructive purge.
 */
export function buildPrivacyRetentionModel(
  snapshot: PrivacyRetentionSnapshot,
): PrivacyRetentionPresentationModel {
  if (snapshot.state === "unavailable") {
    return {
      availability: "unavailable",
      errorMessage: snapshot.message,
      gate: interpretPrivacyRetentionStatus(null),
      dryRun: null,
    };
  }

  return {
    availability: "live",
    errorMessage: null,
    gate: interpretPrivacyRetentionStatus(snapshot.status),
    dryRun: snapshot.dryRun ? toDryRun(snapshot.dryRun) : null,
  };
}
