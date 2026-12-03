import { getAuthHeaders } from "./auth";

export type RoamingReconcileStatus =
  | "DRAFT"
  | "MATCHED_SANDBOX"
  | "MISMATCH"
  | "SUPERSEDED";

export type RoamingSettlementStatus = {
  settlementMode: string;
  exportMode: string;
  liveSettlementAllowed: boolean;
  partnerExportOrPayoutAllowed: boolean;
  sandboxReconcileAllowed: boolean;
};

export type RoamingCdrReconcileRecord = {
  id: string;
  organizationId: string;
  partnerPartyId: string;
  cdrId: string;
  tariffVersionId: string;
  expectedAmountLkr: string;
  partnerAmountLkr: string;
  status: RoamingReconcileStatus;
  liveSettlementAuthorized: boolean;
  note: string;
  version: number;
  createdAt: string;
  updatedAt: string;
};

export type RoamingSettlementSnapshot =
  | {
      state: "live";
      status: RoamingSettlementStatus;
      records: RoamingCdrReconcileRecord[];
    }
  | {
      state: "unavailable";
      message: string;
    };

const ROAMING_SETTLEMENT_QUERY = `
  query OperatorRoamingSettlement($organizationId: ID!) {
    roamingSettlementStatus(organizationId: $organizationId) {
      settlementMode
      exportMode
      liveSettlementAllowed
      partnerExportOrPayoutAllowed
      sandboxReconcileAllowed
    }
    roamingCdrReconcileRecords(organizationId: $organizationId) {
      id
      organizationId
      partnerPartyId
      cdrId
      tariffVersionId
      expectedAmountLkr
      partnerAmountLkr
      status
      liveSettlementAuthorized
      note
      version
      createdAt
      updatedAt
    }
  }
`;

const RECONCILE_STATUSES = new Set<RoamingReconcileStatus>([
  "DRAFT",
  "MATCHED_SANDBOX",
  "MISMATCH",
  "SUPERSEDED",
]);

export function parseRoamingSettlementStatus(
  value: unknown,
): RoamingSettlementStatus | null {
  if (value === null || typeof value !== "object" || Array.isArray(value)) {
    return null;
  }
  const node = value as Record<string, unknown>;
  if (
    typeof node.settlementMode !== "string" ||
    typeof node.exportMode !== "string" ||
    typeof node.liveSettlementAllowed !== "boolean" ||
    typeof node.partnerExportOrPayoutAllowed !== "boolean" ||
    typeof node.sandboxReconcileAllowed !== "boolean"
  ) {
    return null;
  }
  return {
    settlementMode: node.settlementMode,
    exportMode: node.exportMode,
    liveSettlementAllowed: node.liveSettlementAllowed,
    partnerExportOrPayoutAllowed: node.partnerExportOrPayoutAllowed,
    sandboxReconcileAllowed: node.sandboxReconcileAllowed,
  };
}

export function parseRoamingCdrReconcileRecord(
  value: unknown,
): RoamingCdrReconcileRecord | null {
  if (value === null || typeof value !== "object" || Array.isArray(value)) {
    return null;
  }
  const node = value as Record<string, unknown>;
  if (
    typeof node.id !== "string" ||
    typeof node.organizationId !== "string" ||
    typeof node.partnerPartyId !== "string" ||
    typeof node.cdrId !== "string" ||
    typeof node.tariffVersionId !== "string" ||
    typeof node.expectedAmountLkr !== "string" ||
    typeof node.partnerAmountLkr !== "string" ||
    typeof node.status !== "string" ||
    !RECONCILE_STATUSES.has(node.status as RoamingReconcileStatus) ||
    typeof node.liveSettlementAuthorized !== "boolean" ||
    typeof node.note !== "string" ||
    typeof node.version !== "number" ||
    !Number.isFinite(node.version) ||
    typeof node.createdAt !== "string" ||
    typeof node.updatedAt !== "string"
  ) {
    return null;
  }
  return {
    id: node.id,
    organizationId: node.organizationId,
    partnerPartyId: node.partnerPartyId,
    cdrId: node.cdrId,
    tariffVersionId: node.tariffVersionId,
    expectedAmountLkr: node.expectedAmountLkr,
    partnerAmountLkr: node.partnerAmountLkr,
    status: node.status as RoamingReconcileStatus,
    liveSettlementAuthorized: node.liveSettlementAuthorized,
    note: node.note,
    version: node.version,
    createdAt: node.createdAt,
    updatedAt: node.updatedAt,
  };
}

/**
 * Loads INT-02 roaming settlement status + sandbox CDR reconcile records.
 */
export async function getRoamingSettlementSnapshot(
  organizationId?: string | null,
): Promise<RoamingSettlementSnapshot> {
  const org = organizationId?.trim() || "";
  if (!org) {
    return {
      state: "unavailable",
      message: "Organization context is required to load roaming settlement status.",
    };
  }

  const endpoint = process.env.STATION_GRAPHQL_URL;
  if (!endpoint) {
    return {
      state: "unavailable",
      message: "Station API is not configured.",
    };
  }

  try {
    const response = await fetch(endpoint, {
      method: "POST",
      headers: {
        "Content-Type": "application/json",
        ...(await getAuthHeaders()),
      },
      body: JSON.stringify({
        query: ROAMING_SETTLEMENT_QUERY,
        variables: { organizationId: org },
      }),
      cache: "no-store",
      redirect: "error",
      signal: AbortSignal.timeout(5000),
    });

    if (!response.ok) {
      return {
        state: "unavailable",
        message: "Roaming settlement could not be loaded. Try again shortly.",
      };
    }

    const payload = (await response.json()) as {
      data?: {
        roamingSettlementStatus?: unknown;
        roamingCdrReconcileRecords?: unknown;
      };
      errors?: Array<{ message?: string }>;
    };

    if (Array.isArray(payload.errors) && payload.errors.length > 0) {
      return {
        state: "unavailable",
        message: "Roaming settlement could not be loaded. Try again shortly.",
      };
    }

    const status = parseRoamingSettlementStatus(payload.data?.roamingSettlementStatus);
    if (!status || !Array.isArray(payload.data?.roamingCdrReconcileRecords)) {
      return {
        state: "unavailable",
        message: "Roaming settlement could not be loaded. Try again shortly.",
      };
    }

    const records: RoamingCdrReconcileRecord[] = [];
    for (const raw of payload.data.roamingCdrReconcileRecords) {
      const parsed = parseRoamingCdrReconcileRecord(raw);
      if (!parsed) {
        return {
          state: "unavailable",
          message: "Roaming settlement could not be loaded. Try again shortly.",
        };
      }
      records.push(parsed);
    }

    return { state: "live", status, records };
  } catch {
    return {
      state: "unavailable",
      message: "Roaming settlement could not be loaded. Try again shortly.",
    };
  }
}
