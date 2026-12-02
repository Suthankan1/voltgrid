import type { FleetReimbursementClaim, ReimbursementSnapshot } from "./reimbursement-api";
import {
  interpretReimbursementStatus,
  mayExportApprovedClaim,
  type ReimbursementGateInterpretation,
} from "./reimbursement-policy";

export type ReimbursementAvailability = "live" | "unavailable" | "empty" | "needs-fleet";

export type ReimbursementClaimPresentation = {
  id: string;
  status: string;
  chargingType: string;
  driverSubjectId: string;
  energyLabel: string;
  claimedLabel: string;
  approvedLabel: string;
  payoutApplied: boolean;
  exportEligible: boolean;
  createdAt: string;
};

export type ReimbursementPresentationModel = {
  availability: ReimbursementAvailability;
  errorMessage: string | null;
  gate: ReimbursementGateInterpretation;
  fleetId: string | null;
  claimCount: number | null;
  items: ReimbursementClaimPresentation[];
};

function toClaimItem(claim: FleetReimbursementClaim): ReimbursementClaimPresentation {
  return {
    id: claim.id,
    status: claim.status,
    chargingType: claim.chargingType,
    driverSubjectId: claim.driverSubjectId,
    energyLabel: `${claim.energyWh} Wh`,
    claimedLabel: `${claim.claimedMinor} ${claim.currency} (minor)`,
    approvedLabel:
      claim.approvedMinor == null
        ? "—"
        : `${claim.approvedMinor} ${claim.currency} (minor)`,
    payoutApplied: claim.payoutApplied,
    exportEligible: mayExportApprovedClaim(claim.status),
    createdAt: claim.createdAt,
  };
}

/**
 * Builds FLT-03 reimbursement presentation without inventing bank/payroll payout.
 */
export function buildReimbursementModel(
  snapshot: ReimbursementSnapshot,
): ReimbursementPresentationModel {
  if (snapshot.state === "unavailable") {
    return {
      availability: "unavailable",
      errorMessage: snapshot.message,
      gate: interpretReimbursementStatus(null),
      fleetId: null,
      claimCount: null,
      items: [],
    };
  }

  const gate = interpretReimbursementStatus(snapshot.status);
  if (!snapshot.fleetId) {
    return {
      availability: "needs-fleet",
      errorMessage: null,
      gate,
      fleetId: null,
      claimCount: null,
      items: [],
    };
  }

  if (snapshot.claims.length === 0) {
    return {
      availability: "empty",
      errorMessage: null,
      gate,
      fleetId: snapshot.fleetId,
      claimCount: 0,
      items: [],
    };
  }

  return {
    availability: "live",
    errorMessage: null,
    gate,
    fleetId: snapshot.fleetId,
    claimCount: snapshot.claims.length,
    items: snapshot.claims.map(toClaimItem),
  };
}
