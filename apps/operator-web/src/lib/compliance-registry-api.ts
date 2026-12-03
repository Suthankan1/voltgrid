import { getAuthHeaders } from "./auth";
import type { ComplianceRegistryStatusLike } from "./compliance-registry-policy";

export type ComplianceAuthorityRecord = {
  id: string;
  organizationId: string;
  siteId: string | null;
  stationId: string | null;
  authorityType: string;
  issuer: string;
  evidenceReference: string;
  legalSourceId: string;
  legalSourceCounselVerified: boolean;
  effectiveFrom: string;
  expiresAt: string | null;
  reviewStatus: string;
  reviewerId: string | null;
  version: number;
  supersedesId: string | null;
  createdAt: string;
};

export type CommercialActivationEvaluation = {
  allowed: boolean;
  reasonCode: string;
  detail: string | null;
};

export type ComplianceRegistrySnapshot =
  | {
      state: "live";
      status: ComplianceRegistryStatusLike;
      records: ComplianceAuthorityRecord[];
      activation: CommercialActivationEvaluation | null;
    }
  | {
      state: "unavailable";
      message: string;
    };

const COMPLIANCE_REGISTRY_QUERY = `
  query OperatorComplianceRegistry($organizationId: ID!) {
    complianceRegistryStatus(organizationId: $organizationId) {
      counselVerificationMode
      counselVerifiedSourcesPresent
      commercialActivationAllowedByDefault
      registryReadsAllowed
    }
    complianceAuthorityRecords(organizationId: $organizationId) {
      id
      organizationId
      siteId
      stationId
      authorityType
      issuer
      evidenceReference
      legalSourceId
      legalSourceCounselVerified
      effectiveFrom
      expiresAt
      reviewStatus
      reviewerId
      version
      supersedesId
      createdAt
    }
    evaluateCommercialActivation(organizationId: $organizationId) {
      allowed
      reasonCode
      detail
    }
  }
`;

export function parseComplianceRegistryStatus(
  value: unknown,
): ComplianceRegistryStatusLike | null {
  if (value === null || typeof value !== "object" || Array.isArray(value)) {
    return null;
  }
  const node = value as Record<string, unknown>;
  if (
    typeof node.counselVerificationMode !== "string" ||
    typeof node.counselVerifiedSourcesPresent !== "boolean" ||
    typeof node.commercialActivationAllowedByDefault !== "boolean" ||
    typeof node.registryReadsAllowed !== "boolean"
  ) {
    return null;
  }
  return {
    counselVerificationMode: node.counselVerificationMode,
    counselVerifiedSourcesPresent: node.counselVerifiedSourcesPresent,
    commercialActivationAllowedByDefault: node.commercialActivationAllowedByDefault,
    registryReadsAllowed: node.registryReadsAllowed,
  };
}

export function parseComplianceAuthorityRecord(
  value: unknown,
): ComplianceAuthorityRecord | null {
  if (value === null || typeof value !== "object" || Array.isArray(value)) {
    return null;
  }
  const node = value as Record<string, unknown>;
  if (
    typeof node.id !== "string" ||
    typeof node.organizationId !== "string" ||
    typeof node.authorityType !== "string" ||
    typeof node.issuer !== "string" ||
    typeof node.evidenceReference !== "string" ||
    typeof node.legalSourceId !== "string" ||
    typeof node.legalSourceCounselVerified !== "boolean" ||
    typeof node.effectiveFrom !== "string" ||
    typeof node.reviewStatus !== "string" ||
    typeof node.version !== "number" ||
    typeof node.createdAt !== "string" ||
    !(node.siteId === null || typeof node.siteId === "string") ||
    !(node.stationId === null || typeof node.stationId === "string") ||
    !(node.expiresAt === null || typeof node.expiresAt === "string") ||
    !(node.reviewerId === null || typeof node.reviewerId === "string") ||
    !(node.supersedesId === null || typeof node.supersedesId === "string")
  ) {
    return null;
  }
  return {
    id: node.id,
    organizationId: node.organizationId,
    siteId: node.siteId,
    stationId: node.stationId,
    authorityType: node.authorityType,
    issuer: node.issuer,
    evidenceReference: node.evidenceReference,
    legalSourceId: node.legalSourceId,
    legalSourceCounselVerified: node.legalSourceCounselVerified,
    effectiveFrom: node.effectiveFrom,
    expiresAt: node.expiresAt,
    reviewStatus: node.reviewStatus,
    reviewerId: node.reviewerId,
    version: node.version,
    supersedesId: node.supersedesId,
    createdAt: node.createdAt,
  };
}

export function parseCommercialActivationEvaluation(
  value: unknown,
): CommercialActivationEvaluation | null {
  if (value === null || typeof value !== "object" || Array.isArray(value)) {
    return null;
  }
  const node = value as Record<string, unknown>;
  if (
    typeof node.allowed !== "boolean" ||
    typeof node.reasonCode !== "string" ||
    !(node.detail === null || typeof node.detail === "string")
  ) {
    return null;
  }
  return {
    allowed: node.allowed,
    reasonCode: node.reasonCode,
    detail: node.detail,
  };
}

/**
 * Loads ADM-01 compliance registry status + authority records + activation evaluation.
 * Missing organization or malformed payloads stay unavailable.
 */
export async function getComplianceRegistrySnapshot(
  organizationId: string | null | undefined,
): Promise<ComplianceRegistrySnapshot> {
  const endpoint = process.env.STATION_GRAPHQL_URL;
  if (!endpoint) {
    return { state: "unavailable", message: "Station API is not configured." };
  }
  if (!organizationId) {
    return {
      state: "unavailable",
      message: "Active organization is required to load the compliance registry.",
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
        query: COMPLIANCE_REGISTRY_QUERY,
        variables: { organizationId },
      }),
      cache: "no-store",
      redirect: "error",
      signal: AbortSignal.timeout(5000),
    });

    if (!response.ok) {
      return {
        state: "unavailable",
        message: "Compliance registry data could not be loaded. Try again shortly.",
      };
    }

    const payload = (await response.json()) as {
      data?: {
        complianceRegistryStatus?: unknown;
        complianceAuthorityRecords?: unknown;
        evaluateCommercialActivation?: unknown;
      };
      errors?: Array<{ message?: string }>;
    };

    if (Array.isArray(payload.errors) && payload.errors.length > 0) {
      return {
        state: "unavailable",
        message: "Compliance registry data could not be loaded. Try again shortly.",
      };
    }

    const status = parseComplianceRegistryStatus(payload.data?.complianceRegistryStatus);
    if (!status) {
      return {
        state: "unavailable",
        message: "Compliance registry data could not be loaded. Try again shortly.",
      };
    }

    if (!Array.isArray(payload.data?.complianceAuthorityRecords)) {
      return {
        state: "unavailable",
        message: "Compliance registry data could not be loaded. Try again shortly.",
      };
    }

    const records: ComplianceAuthorityRecord[] = [];
    for (const raw of payload.data.complianceAuthorityRecords) {
      const parsed = parseComplianceAuthorityRecord(raw);
      if (!parsed) {
        return {
          state: "unavailable",
          message: "Compliance registry data could not be loaded. Try again shortly.",
        };
      }
      records.push(parsed);
    }

    const activation = parseCommercialActivationEvaluation(
      payload.data?.evaluateCommercialActivation,
    );

    return { state: "live", status, records, activation };
  } catch {
    return {
      state: "unavailable",
      message: "Compliance registry data could not be loaded. Try again shortly.",
    };
  }
}
