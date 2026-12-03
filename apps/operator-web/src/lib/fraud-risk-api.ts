import { loadOperationsCollectionPage } from "./operations-collection-page";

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
      limited: boolean;
      nextCursor: string | null;
    }
  | {
      state: "unavailable";
      message: string;
    };

const STATUS = `
  fraudRiskStatus(organizationId: $organizationId) { adverseActionMode adverseActionAllowed manualReviewRequired }
`;
const FLAG_FIELDS = `
  id organizationId ruleId signalType subjectType subjectId operationRef explanation evidenceRedacted
  reviewStatus reviewerUserId reviewDecision reviewNote createdAt reviewedAt adverseActionApplied
`;
const COLLECTION = {
  query: `query OperatorFraudRiskQueue($organizationId: String!, $after: String, $first: Int!) {
    ${STATUS}
    fraudRiskQueueConnection(organizationId: $organizationId, first: $first, after: $after) {
      nodes { ${FLAG_FIELDS} }
      pageInfo { hasNextPage endCursor }
    }
  }`,
  legacyQuery: `query OperatorFraudRiskQueueLegacy($organizationId: String!, $first: Int!) {
    ${STATUS}
    fraudRiskQueue(organizationId: $organizationId, first: $first) { ${FLAG_FIELDS} }
  }`,
  field: "fraudRiskQueueConnection",
  legacyField: "fraudRiskQueue",
  missingKeyCode: "FRAUD_RISK_QUEUE_CURSOR_UNCONFIGURED",
  invalidCursorMessage: "Invalid fraud risk queue cursor",
};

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

export async function getFraudRiskSnapshot(
  organizationId?: string | null,
  first?: number,
  after?: string | string[],
): Promise<FraudRiskSnapshot> {
  const loadFailure = "Fraud risk queue could not be loaded. Try again shortly.";
  if (first !== undefined && (!Number.isInteger(first) || first < -2147483648 || first > 2147483647)) {
    return { state: "unavailable", message: loadFailure };
  }
  const size = Math.min(50, Math.max(1, first ?? 20));
  const page = await loadOperationsCollectionPage(
    { ...COLLECTION, first: size, legacyFirst: first === undefined ? 50 : size }, organizationId, after,
  );
  if (page.state !== "live") {
    const messages = {
      "missing-organization": "An active organization is required to load the risk queue.",
      "missing-endpoint": "Operations API is not configured.",
      "invalid-link": "This risk queue page link is no longer valid. Return to the first page.",
      "pagination-unavailable": "Risk queue pagination is unavailable. Return to the first page for the oldest flags.",
      unavailable: loadFailure,
    };
    return { state: "unavailable", message: messages[page.state] };
  }
  const status = parseFraudRiskStatus(page.data.fraudRiskStatus);
  if (!status) return { state: "unavailable", message: loadFailure };
  const flags: FraudRiskFlag[] = [];
  for (const row of page.rows) {
    const parsed = parseFraudRiskFlag(row);
    if (!parsed || parsed.organizationId !== page.organizationId || parsed.reviewStatus !== "QUEUED") {
      return { state: "unavailable", message: loadFailure };
    }
    flags.push(parsed);
  }
  return { state: "live", status, flags, limited: page.limited, nextCursor: page.nextCursor };
}
