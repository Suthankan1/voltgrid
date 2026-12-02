import type {
  LoadManagementSnapshot,
  SiteImportLimit,
  StaticLoadAllocation,
} from "./load-management-api";
import {
  interpretLoadManagementStatus,
  remainingAmps as computeRemainingAmps,
  type LoadManagementGateInterpretation,
} from "./load-management-policy";

export type LoadManagementAvailability =
  | "live"
  | "unavailable"
  | "empty"
  | "needs-site";

export type LoadAllocationPresentation = {
  id: string;
  stationLabel: string;
  allocatedAmps: number;
  createdAt: string;
};

export type LoadManagementPresentationModel = {
  availability: LoadManagementAvailability;
  errorMessage: string | null;
  gate: LoadManagementGateInterpretation;
  siteId: string | null;
  importLimitAmps: number | null;
  importLimitStatus: string | null;
  importLimitSource: string | null;
  phaseCount: number | null;
  remainingAmps: number | null;
  allocatedTotalAmps: number | null;
  allocationCount: number | null;
  allocations: LoadAllocationPresentation[];
};

function toAllocation(row: StaticLoadAllocation): LoadAllocationPresentation {
  return {
    id: row.id,
    stationLabel: `${row.stationId} · EVSE ${row.evseId}`,
    allocatedAmps: row.allocatedAmps,
    createdAt: row.createdAt,
  };
}

function sumAllocated(allocations: StaticLoadAllocation[]): number {
  return allocations.reduce((sum, row) => sum + row.allocatedAmps, 0);
}

function presentLimit(limit: SiteImportLimit | null): {
  importLimitAmps: number | null;
  importLimitStatus: string | null;
  importLimitSource: string | null;
  phaseCount: number | null;
} {
  if (!limit) {
    return {
      importLimitAmps: null,
      importLimitStatus: null,
      importLimitSource: null,
      phaseCount: null,
    };
  }
  return {
    importLimitAmps: limit.limitAmps,
    importLimitStatus: limit.status,
    importLimitSource: limit.source,
    phaseCount: limit.phaseCount,
  };
}

/**
 * Builds ENR-01 load management presentation without enabling dynamic dispatch.
 */
export function buildLoadManagementModel(
  snapshot: LoadManagementSnapshot,
): LoadManagementPresentationModel {
  if (snapshot.state === "unavailable") {
    return {
      availability: "unavailable",
      errorMessage: snapshot.message,
      gate: interpretLoadManagementStatus(null),
      siteId: null,
      importLimitAmps: null,
      importLimitStatus: null,
      importLimitSource: null,
      phaseCount: null,
      remainingAmps: null,
      allocatedTotalAmps: null,
      allocationCount: null,
      allocations: [],
    };
  }

  const gate = interpretLoadManagementStatus(snapshot.status);
  if (!snapshot.siteId) {
    return {
      availability: "needs-site",
      errorMessage: null,
      gate,
      siteId: null,
      importLimitAmps: null,
      importLimitStatus: null,
      importLimitSource: null,
      phaseCount: null,
      remainingAmps: null,
      allocatedTotalAmps: null,
      allocationCount: null,
      allocations: [],
    };
  }

  const limitFields = presentLimit(snapshot.importLimit);
  const allocatedTotal = sumAllocated(snapshot.allocations);
  const remaining =
    snapshot.remainingAmps ??
    (snapshot.importLimit
      ? computeRemainingAmps(snapshot.importLimit.limitAmps, allocatedTotal)
      : null);

  if (!snapshot.importLimit && snapshot.allocations.length === 0) {
    return {
      availability: "empty",
      errorMessage: null,
      gate,
      siteId: snapshot.siteId,
      ...limitFields,
      remainingAmps: remaining,
      allocatedTotalAmps: 0,
      allocationCount: 0,
      allocations: [],
    };
  }

  return {
    availability: "live",
    errorMessage: null,
    gate,
    siteId: snapshot.siteId,
    ...limitFields,
    remainingAmps: remaining,
    allocatedTotalAmps: allocatedTotal,
    allocationCount: snapshot.allocations.length,
    allocations: snapshot.allocations.map(toAllocation),
  };
}
