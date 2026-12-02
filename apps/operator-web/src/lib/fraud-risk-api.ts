import { getAuthHeaders } from "./auth";

export type FraudSignalType =
  | "DUPLICATE_START"
  | "DUPLICATE_PAYMENT"
  | "SUSPICIOUS_TOKEN"
  | "REFUND_ABUSE"
  | "ABNORMAL_USAGE";

export type FraudReviewStatus =
  | "QUEUED"
  | "IN_REVIEW"
  | "CLEARED"
  | "CONFIRMED"
  | "APPEALED";

export type FraudRiskStatus = {
  adverseActionMode: string;
  adverseActionAllowed: boolean;
  manualReviewRequired: boolean;
};

export type FraudRiskFlag = {
  id: string;
  organizationId: string;
  ruleId: string;
  signalType: FraudSignalType;
  subjectType: string;
  subjectId: string;
  operationRef: string;
  explanation: string;
  evidenceRedacted: string;
  reviewStatus: FraudReviewStatus;
  reviewerUserId: string | null;
  reviewDecision: string | null;
  reviewNote: string | null;
  createdAt: string;
  reviewedAt: string | null;
  adverseActionApplied: boolean;
};

export type FraudRiskSnapshot =
  | {
      state: "live";
      status: FraudRiskStatus;
      flags: FraudRiskFlag[];
    }
  | {
      state: "unavailable";
      message: string;
    };

const FRAUD_RISK_QUEUE_QUERY = `
  query OperatorFraudRiskQueue($organizationId: String, $first: Int) {
    fraudRiskStatus(organizationId: $organizationId) {
      adverseActionMode
      adverseActionAllowed
      manualReviewRequired
    }
    fraudRiskQueue(organizationId: $organizationId, first: $first) {
      id
      organizationId
      ruleId
      signalType
      subjectType
      subjectId
      operationRef
      explanation
      evidenceRedacted
      reviewStatus
      reviewerUserId
      reviewDecision
      reviewNote
      createdAt
      reviewedAt
      adverseActionApplied
    }
  }
`;

const SIGNAL_TYPES = new Set<FraudSignalType>([
  "DUPLICATE_START",
  "DUPLICATE_PAYMENT",
  "SUSPICIOUS_TOKEN",
  "REFUND_ABUSE",
  "ABNORMAL_USAGE",
]);

const REVIEW_STATUSES = new Set<FraudReviewStatus>([
  "QUEUED",
  "IN_REVIEW",
  "CLEARED",
  "CONFIRMED",
  "APPEALED",
]);

export function parseFraudRiskStatus(value: unknown): FraudRiskStatus | null {
  if (value === null || typeof value !== "object" || Array.isArray(value)) {
    return null;
  }
  const node = value as Record<string, unknown>;
  if (
    typeof node.adverseActionMode !== "string" ||
    typeof node.adverseActionAllowed !== "boolean" ||
    typeof node.manualReviewRequired !== "boolean"
  ) {
    return null;
  }
  return {
    adverseActionMode: node.adverseActionMode,
    adverseActionAllowed: node.adverseActionAllowed,
    manualReviewRequired: node.manualReviewRequired,
  };
}

export function parseFraudRiskFlag(value: unknown): FraudRiskFlag | null {
  if (value === null || typeof value !== "object" || Array.isArray(value)) {
    return null;
  }
  const node = value as Record<string, unknown>;
  if (
    typeof node.id !== "string" ||
    typeof node.organizationId !== "string" ||
    typeof node.ruleId !== "string" ||
    typeof node.signalType !== "string" ||
    !SIGNAL_TYPES.has(node.signalType as FraudSignalType) ||
    typeof node.subjectType !== "string" ||
    typeof node.subjectId !== "string" ||
    typeof node.operationRef !== "string" ||
    typeof node.explanation !== "string" ||
    typeof node.evidenceRedacted !== "string" ||
    typeof node.reviewStatus !== "string" ||
    !REVIEW_STATUSES.has(node.reviewStatus as FraudReviewStatus) ||
    typeof node.createdAt !== "string" ||
    typeof node.adverseActionApplied !== "boolean"
  ) {
    return null;
  }
  if (
    !(node.reviewerUserId === null || typeof node.reviewerUserId === "string") ||
    !(node.reviewDecision === null || typeof node.reviewDecision === "string") ||
    !(node.reviewNote === null || typeof node.reviewNote === "string") ||
    !(node.reviewedAt === null || typeof node.reviewedAt === "string")
  ) {
    return null;
  }
  return {
    id: node.id,
    organizationId: node.organizationId,
    ruleId: node.ruleId,
    signalType: node.signalType as FraudSignalType,
    subjectType: node.subjectType,
    subjectId: node.subjectId,
    operationRef: node.operationRef,
    explanation: node.explanation,
    evidenceRedacted: node.evidenceRedacted,
    reviewStatus: node.reviewStatus as FraudReviewStatus,
    reviewerUserId: node.reviewerUserId,
    reviewDecision: node.reviewDecision,
    reviewNote: node.reviewNote,
    createdAt: node.createdAt,
    reviewedAt: node.reviewedAt,
    adverseActionApplied: node.adverseActionApplied,
  };
}

/**
 * Loads ADM-04 fraud risk status + bounded queue from Operations Service.
 */
export async function getFraudRiskSnapshot(
  organizationId?: string | null,
  first = 20,
): Promise<FraudRiskSnapshot> {
  const endpoint = process.env.OPERATIONS_GRAPHQL_URL;
  if (!endpoint) {
    return {
      state: "unavailable",
      message: "Operations API is not configured.",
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
        query: FRAUD_RISK_QUEUE_QUERY,
        variables: { organizationId: organizationId ?? null, first },
      }),
      cache: "no-store",
      signal: AbortSignal.timeout(5000),
    });

    if (!response.ok) {
      return {
        state: "unavailable",
        message: "Fraud risk queue could not be loaded. Try again shortly.",
      };
    }

    const payload = (await response.json()) as {
      data?: {
        fraudRiskStatus?: unknown;
        fraudRiskQueue?: unknown;
      };
      errors?: Array<{ message?: string }>;
    };

    if (Array.isArray(payload.errors) && payload.errors.length > 0) {
      return {
        state: "unavailable",
        message: "Fraud risk queue could not be loaded. Try again shortly.",
      };
    }

    const status = parseFraudRiskStatus(payload.data?.fraudRiskStatus);
    if (!status || !Array.isArray(payload.data?.fraudRiskQueue)) {
      return {
        state: "unavailable",
        message: "Fraud risk queue could not be loaded. Try again shortly.",
      };
    }

    const flags: FraudRiskFlag[] = [];
    for (const raw of payload.data.fraudRiskQueue) {
      const parsed = parseFraudRiskFlag(raw);
      if (!parsed) {
        return {
          state: "unavailable",
          message: "Fraud risk queue could not be loaded. Try again shortly.",
        };
      }
      flags.push(parsed);
    }

    return { state: "live", status, flags };
  } catch {
    return {
      state: "unavailable",
      message: "Fraud risk queue could not be loaded. Try again shortly.",
    };
  }
}
