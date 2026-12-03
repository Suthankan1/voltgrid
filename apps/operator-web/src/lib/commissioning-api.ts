import { getAuthHeaders } from "./auth";

export type CommissioningCaseStatus =
  | "DRAFT"
  | "SUBMITTED"
  | "APPROVED"
  | "REJECTED"
  | "EXPIRED";

export type CommissioningActivationDecision = {
  allowed: boolean;
  reasonCode: string;
  detail: string | null;
  commercialActivationWired: boolean;
};

export type CommissioningCase = {
  id: string;
  organizationId: string;
  siteId: string;
  caseKey: string;
  version: number;
  status: CommissioningCaseStatus;
  capacityKw: number | null;
  checklistVersion: string;
  technicianUserId: string;
  reviewerUserId: string | null;
  rejectionReason: string | null;
  submittedAt: string | null;
  reviewedAt: string | null;
  expiresAt: string | null;
  createdAt: string;
  updatedAt: string;
  commercialActivationWired: boolean;
};

export type CommissioningSnapshot =
  | {
      state: "live";
      activation: CommissioningActivationDecision;
      history: CommissioningCase[];
      siteId: string;
      caseKey: string | null;
    }
  | {
      state: "unconfigured";
      message: string;
    }
  | {
      state: "unavailable";
      message: string;
    };

const COMMISSIONING_QUERY = `
  query OperatorCommissioning($organizationId: ID!, $siteId: ID!, $caseKey: String!, $includeHistory: Boolean!) {
    commissioningActivation(organizationId: $organizationId, siteId: $siteId) {
      allowed
      reasonCode
      detail
      commercialActivationWired
    }
    commissioningCaseHistory(
      organizationId: $organizationId
      siteId: $siteId
      caseKey: $caseKey
    ) @include(if: $includeHistory) {
      id
      organizationId
      siteId
      caseKey
      version
      status
      capacityKw
      checklistVersion
      technicianUserId
      reviewerUserId
      rejectionReason
      submittedAt
      reviewedAt
      expiresAt
      createdAt
      updatedAt
      commercialActivationWired
    }
  }
`;

const CASE_STATUSES = new Set<CommissioningCaseStatus>([
  "DRAFT",
  "SUBMITTED",
  "APPROVED",
  "REJECTED",
  "EXPIRED",
]);

export function parseCommissioningActivation(
  value: unknown,
): CommissioningActivationDecision | null {
  if (value === null || typeof value !== "object" || Array.isArray(value)) {
    return null;
  }
  const node = value as Record<string, unknown>;
  if (
    typeof node.allowed !== "boolean" ||
    typeof node.reasonCode !== "string" ||
    typeof node.commercialActivationWired !== "boolean" ||
    !(node.detail === null || typeof node.detail === "string")
  ) {
    return null;
  }
  return {
    allowed: node.allowed,
    reasonCode: node.reasonCode,
    detail: node.detail,
    commercialActivationWired: node.commercialActivationWired,
  };
}

export function parseCommissioningCase(value: unknown): CommissioningCase | null {
  if (value === null || typeof value !== "object" || Array.isArray(value)) {
    return null;
  }
  const node = value as Record<string, unknown>;
  if (
    typeof node.id !== "string" ||
    typeof node.organizationId !== "string" ||
    typeof node.siteId !== "string" ||
    typeof node.caseKey !== "string" ||
    typeof node.version !== "number" ||
    !Number.isFinite(node.version) ||
    typeof node.status !== "string" ||
    !CASE_STATUSES.has(node.status as CommissioningCaseStatus) ||
    typeof node.checklistVersion !== "string" ||
    typeof node.technicianUserId !== "string" ||
    typeof node.createdAt !== "string" ||
    typeof node.updatedAt !== "string" ||
    typeof node.commercialActivationWired !== "boolean" ||
    !(node.capacityKw === null || typeof node.capacityKw === "number") ||
    !(node.reviewerUserId === null || typeof node.reviewerUserId === "string") ||
    !(node.rejectionReason === null || typeof node.rejectionReason === "string") ||
    !(node.submittedAt === null || typeof node.submittedAt === "string") ||
    !(node.reviewedAt === null || typeof node.reviewedAt === "string") ||
    !(node.expiresAt === null || typeof node.expiresAt === "string")
  ) {
    return null;
  }
  return {
    id: node.id,
    organizationId: node.organizationId,
    siteId: node.siteId,
    caseKey: node.caseKey,
    version: node.version,
    status: node.status as CommissioningCaseStatus,
    capacityKw: node.capacityKw,
    checklistVersion: node.checklistVersion,
    technicianUserId: node.technicianUserId,
    reviewerUserId: node.reviewerUserId,
    rejectionReason: node.rejectionReason,
    submittedAt: node.submittedAt,
    reviewedAt: node.reviewedAt,
    expiresAt: node.expiresAt,
    createdAt: node.createdAt,
    updatedAt: node.updatedAt,
    commercialActivationWired: node.commercialActivationWired,
  };
}

/**
 * Loads HOST-02 commissioning activation (+ optional case history) from Station Service.
 */
export async function getCommissioningSnapshot(input: {
  organizationId?: string | null;
  siteId?: string | null;
  caseKey?: string | null;
}): Promise<CommissioningSnapshot> {
  const organizationId = input.organizationId?.trim() || "";
  const siteId = input.siteId?.trim() || "";
  const caseKey = input.caseKey?.trim() || "";

  if (!organizationId || !siteId) {
    return {
      state: "unconfigured",
      message:
        "Organization and site are required for commissioning activation. Set an active organization and OPERATOR_SITE_ID.",
    };
  }

  const endpoint = process.env.STATION_GRAPHQL_URL;
  if (!endpoint) {
    return {
      state: "unavailable",
      message: "Station API is not configured.",
    };
  }

  const includeHistory = caseKey.length > 0;

  try {
    const response = await fetch(endpoint, {
      method: "POST",
      headers: {
        "Content-Type": "application/json",
        ...(await getAuthHeaders()),
      },
      body: JSON.stringify({
        query: COMMISSIONING_QUERY,
        variables: {
          organizationId,
          siteId,
          caseKey: includeHistory ? caseKey : "_",
          includeHistory,
        },
      }),
      cache: "no-store",
      redirect: "error",
      signal: AbortSignal.timeout(5000),
    });

    if (!response.ok) {
      return {
        state: "unavailable",
        message: "Commissioning status could not be loaded. Try again shortly.",
      };
    }

    const payload = (await response.json()) as {
      data?: {
        commissioningActivation?: unknown;
        commissioningCaseHistory?: unknown;
      };
      errors?: Array<{ message?: string }>;
    };

    if (Array.isArray(payload.errors) && payload.errors.length > 0) {
      return {
        state: "unavailable",
        message: "Commissioning status could not be loaded. Try again shortly.",
      };
    }

    const activation = parseCommissioningActivation(payload.data?.commissioningActivation);
    if (!activation) {
      return {
        state: "unavailable",
        message: "Commissioning status could not be loaded. Try again shortly.",
      };
    }

    const history: CommissioningCase[] = [];
    if (includeHistory) {
      if (!Array.isArray(payload.data?.commissioningCaseHistory)) {
        return {
          state: "unavailable",
          message: "Commissioning case history could not be loaded. Try again shortly.",
        };
      }
      for (const raw of payload.data.commissioningCaseHistory) {
        const parsed = parseCommissioningCase(raw);
        if (!parsed) {
          return {
            state: "unavailable",
            message: "Commissioning case history could not be loaded. Try again shortly.",
          };
        }
        history.push(parsed);
      }
    }

    return {
      state: "live",
      activation,
      history,
      siteId,
      caseKey: includeHistory ? caseKey : null,
    };
  } catch {
    return {
      state: "unavailable",
      message: "Commissioning status could not be loaded. Try again shortly.",
    };
  }
}
