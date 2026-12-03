import { getAuthHeaders } from "./auth";
import type { ReimbursementStatusLike } from "./reimbursement-policy";

export type FleetReimbursementClaim = {
  id: string;
  organizationId: string;
  fleetId: string;
  policyId: string;
  driverSubjectId: string;
  vehicleId: string | null;
  chargingType: string;
  evidenceRef: string;
  sessionRef: string | null;
  energyWh: number;
  claimedMinor: number;
  approvedMinor: number | null;
  currency: string;
  status: string;
  reviewNote: string | null;
  payoutApplied: boolean;
  createdAt: string;
  updatedAt: string;
};

export type ReimbursementSnapshot =
  | {
      state: "live";
      status: ReimbursementStatusLike;
      claims: FleetReimbursementClaim[];
      fleetId: string | null;
    }
  | {
      state: "unavailable";
      message: string;
    };

const REIMBURSEMENT_STATUS_QUERY = `
  query OperatorReimbursementStatus($organizationId: ID!) {
    reimbursementStatus(organizationId: $organizationId) {
      payoutMode
      payoutEnabled
      accountingExportAllowed
    }
  }
`;

const REIMBURSEMENT_CLAIMS_QUERY = `
  query OperatorFleetReimbursementClaims($organizationId: ID!, $fleetId: ID!) {
    reimbursementStatus(organizationId: $organizationId) {
      payoutMode
      payoutEnabled
      accountingExportAllowed
    }
    fleetReimbursementClaims(organizationId: $organizationId, fleetId: $fleetId) {
      id
      organizationId
      fleetId
      policyId
      driverSubjectId
      vehicleId
      chargingType
      evidenceRef
      sessionRef
      energyWh
      claimedMinor
      approvedMinor
      currency
      status
      reviewNote
      payoutApplied
      createdAt
      updatedAt
    }
  }
`;

export function parseReimbursementStatus(
  value: unknown,
): ReimbursementStatusLike | null {
  if (value === null || typeof value !== "object" || Array.isArray(value)) {
    return null;
  }
  const node = value as Record<string, unknown>;
  if (
    typeof node.payoutMode !== "string" ||
    typeof node.payoutEnabled !== "boolean" ||
    typeof node.accountingExportAllowed !== "boolean"
  ) {
    return null;
  }
  return {
    payoutMode: node.payoutMode,
    payoutEnabled: node.payoutEnabled,
    accountingExportAllowed: node.accountingExportAllowed,
  };
}

export function parseFleetReimbursementClaim(
  value: unknown,
): FleetReimbursementClaim | null {
  if (value === null || typeof value !== "object" || Array.isArray(value)) {
    return null;
  }
  const node = value as Record<string, unknown>;
  if (
    typeof node.id !== "string" ||
    typeof node.organizationId !== "string" ||
    typeof node.fleetId !== "string" ||
    typeof node.policyId !== "string" ||
    typeof node.driverSubjectId !== "string" ||
    typeof node.chargingType !== "string" ||
    typeof node.evidenceRef !== "string" ||
    typeof node.energyWh !== "number" ||
    typeof node.claimedMinor !== "number" ||
    typeof node.currency !== "string" ||
    typeof node.status !== "string" ||
    typeof node.payoutApplied !== "boolean" ||
    typeof node.createdAt !== "string" ||
    typeof node.updatedAt !== "string" ||
    !(node.vehicleId === null || typeof node.vehicleId === "string") ||
    !(node.sessionRef === null || typeof node.sessionRef === "string") ||
    !(node.approvedMinor === null || typeof node.approvedMinor === "number") ||
    !(node.reviewNote === null || typeof node.reviewNote === "string")
  ) {
    return null;
  }
  return {
    id: node.id,
    organizationId: node.organizationId,
    fleetId: node.fleetId,
    policyId: node.policyId,
    driverSubjectId: node.driverSubjectId,
    vehicleId: node.vehicleId,
    chargingType: node.chargingType,
    evidenceRef: node.evidenceRef,
    sessionRef: node.sessionRef,
    energyWh: node.energyWh,
    claimedMinor: node.claimedMinor,
    approvedMinor: node.approvedMinor,
    currency: node.currency,
    status: node.status,
    reviewNote: node.reviewNote,
    payoutApplied: node.payoutApplied,
    createdAt: node.createdAt,
    updatedAt: node.updatedAt,
  };
}

/**
 * Loads FLT-03 reimbursement status + optional fleet claims.
 * Missing organization/fleet or malformed payloads stay unavailable.
 */
export async function getReimbursementSnapshot(input: {
  organizationId: string | null | undefined;
  fleetId?: string | null;
}): Promise<ReimbursementSnapshot> {
  const endpoint = process.env.STATION_GRAPHQL_URL;
  if (!endpoint) {
    return { state: "unavailable", message: "Station API is not configured." };
  }
  if (!input.organizationId) {
    return {
      state: "unavailable",
      message: "Active organization is required to load reimbursement claims.",
    };
  }

  const fleetId = input.fleetId?.trim() || "";
  const includeClaims = fleetId.length > 0;

  try {
    const response = await fetch(endpoint, {
      method: "POST",
      headers: {
        "Content-Type": "application/json",
        ...(await getAuthHeaders()),
      },
      body: JSON.stringify({
        query: includeClaims ? REIMBURSEMENT_CLAIMS_QUERY : REIMBURSEMENT_STATUS_QUERY,
        variables: includeClaims
          ? { organizationId: input.organizationId, fleetId }
          : { organizationId: input.organizationId },
      }),
      cache: "no-store",
      redirect: "error",
      signal: AbortSignal.timeout(5000),
    });

    if (!response.ok) {
      return {
        state: "unavailable",
        message: "Reimbursement data could not be loaded. Try again shortly.",
      };
    }

    const payload = (await response.json()) as {
      data?: {
        reimbursementStatus?: unknown;
        fleetReimbursementClaims?: unknown;
      };
      errors?: Array<{ message?: string }>;
    };

    if (Array.isArray(payload.errors) && payload.errors.length > 0) {
      return {
        state: "unavailable",
        message: "Reimbursement data could not be loaded. Try again shortly.",
      };
    }

    const status = parseReimbursementStatus(payload.data?.reimbursementStatus);
    if (!status) {
      return {
        state: "unavailable",
        message: "Reimbursement data could not be loaded. Try again shortly.",
      };
    }

    if (!includeClaims) {
      return { state: "live", status, claims: [], fleetId: null };
    }

    if (!Array.isArray(payload.data?.fleetReimbursementClaims)) {
      return {
        state: "unavailable",
        message: "Reimbursement data could not be loaded. Try again shortly.",
      };
    }

    const claims: FleetReimbursementClaim[] = [];
    for (const raw of payload.data.fleetReimbursementClaims) {
      const parsed = parseFleetReimbursementClaim(raw);
      if (!parsed) {
        return {
          state: "unavailable",
          message: "Reimbursement data could not be loaded. Try again shortly.",
        };
      }
      claims.push(parsed);
    }

    return { state: "live", status, claims, fleetId };
  } catch {
    return {
      state: "unavailable",
      message: "Reimbursement data could not be loaded. Try again shortly.",
    };
  }
}
