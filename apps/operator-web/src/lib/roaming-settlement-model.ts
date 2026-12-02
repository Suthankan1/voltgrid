import type {
  RoamingCdrReconcileRecord,
  RoamingSettlementSnapshot,
} from "./roaming-settlement-api";
import {
  interpretRoamingSettlementStatus,
  type RoamingSettlementGateInterpretation,
} from "./roaming-settlement-policy";

export type RoamingSettlementAvailability = "live" | "unavailable" | "empty";

export type RoamingReconcilePresentation = {
  id: string;
  partnerPartyId: string;
  cdrId: string;
  tariffVersionId: string;
  expectedAmountLkr: string;
  partnerAmountLkr: string;
  status: RoamingCdrReconcileRecord["status"];
  note: string;
  createdAt: string;
  liveSettlementAuthorized: boolean;
  liveClaimHonest: boolean;
};

export type RoamingSettlementPresentationModel = {
  availability: RoamingSettlementAvailability;
  errorMessage: string | null;
  gate: RoamingSettlementGateInterpretation;
  sandboxReconcileAllowed: boolean;
  items: RoamingReconcilePresentation[];
};

function toItem(record: RoamingCdrReconcileRecord): RoamingReconcilePresentation {
  return {
    id: record.id,
    partnerPartyId: record.partnerPartyId,
    cdrId: record.cdrId,
    tariffVersionId: record.tariffVersionId,
    expectedAmountLkr: record.expectedAmountLkr,
    partnerAmountLkr: record.partnerAmountLkr,
    status: record.status,
    note: record.note,
    createdAt: record.createdAt,
    liveSettlementAuthorized: false,
    liveClaimHonest: record.liveSettlementAuthorized === false,
  };
}

/**
 * Builds INT-02 roaming settlement presentation without enabling live partner settlement.
 */
export function buildRoamingSettlementModel(
  snapshot: RoamingSettlementSnapshot,
): RoamingSettlementPresentationModel {
  if (snapshot.state === "unavailable") {
    return {
      availability: "unavailable",
      errorMessage: snapshot.message,
      gate: interpretRoamingSettlementStatus(null),
      sandboxReconcileAllowed: false,
      items: [],
    };
  }

  const gate = interpretRoamingSettlementStatus(snapshot.status);
  if (snapshot.records.length === 0) {
    return {
      availability: "empty",
      errorMessage: null,
      gate,
      sandboxReconcileAllowed: gate.sandboxReconcileAllowed,
      items: [],
    };
  }

  return {
    availability: "live",
    errorMessage: null,
    gate,
    sandboxReconcileAllowed: gate.sandboxReconcileAllowed,
    items: snapshot.records.map(toItem),
  };
}
