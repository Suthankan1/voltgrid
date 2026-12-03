import { getAuthHeaders } from "./auth";
import type { RefundProviderStatusLike, RefundRequestLike } from "./refund-policy";

export type RefundSnapshot =
  | {
      state: "live";
      status: RefundProviderStatusLike;
      receiptId: string | null;
      requests: RefundRequestLike[];
    }
  | {
      state: "unavailable";
      message: string;
      receiptId: string | null;
    };

const STATUS_QUERY = `
  query OperatorRefundProviderStatus($organizationId: ID!) {
    refundProviderStatus(organizationId: $organizationId) {
      providerPayoutStatus
      providerPayoutEnabled
    }
  }
`;

const STATUS_WITH_RECEIPT_QUERY = `
  query OperatorRefundRequests($organizationId: ID!, $receiptId: ID!) {
    refundProviderStatus(organizationId: $organizationId) {
      providerPayoutStatus
      providerPayoutEnabled
    }
    refundRequests(organizationId: $organizationId, receiptId: $receiptId) {
      id
      organizationId
      receiptId
      stationId
      transactionId
      amountLkr
      currency
      status
      reasonCode
      providerPayoutStatus
      ledgerGroupId
      createdAt
      createdBy
      fundsTransferred
    }
  }
`;

export function resolveRefundReceiptId(): string | null {
  const raw =
    typeof process !== "undefined" && process.env?.OPERATOR_REFUND_RECEIPT_ID
      ? process.env.OPERATOR_REFUND_RECEIPT_ID.trim()
      : "";
  return raw || null;
}

export function parseRefundProviderStatus(value: unknown): RefundProviderStatusLike | null {
  if (value === null || typeof value !== "object" || Array.isArray(value)) {
    return null;
  }
  const node = value as Record<string, unknown>;
  if (
    typeof node.providerPayoutStatus !== "string" ||
    typeof node.providerPayoutEnabled !== "boolean"
  ) {
    return null;
  }
  return {
    providerPayoutStatus: node.providerPayoutStatus,
    providerPayoutEnabled: node.providerPayoutEnabled,
  };
}

export function parseRefundRequest(value: unknown): RefundRequestLike | null {
  if (value === null || typeof value !== "object" || Array.isArray(value)) {
    return null;
  }
  const node = value as Record<string, unknown>;
  if (
    typeof node.id !== "string" ||
    typeof node.organizationId !== "string" ||
    typeof node.receiptId !== "string" ||
    typeof node.stationId !== "string" ||
    typeof node.transactionId !== "string" ||
    typeof node.amountLkr !== "number" ||
    typeof node.currency !== "string" ||
    typeof node.status !== "string" ||
    typeof node.reasonCode !== "string" ||
    typeof node.providerPayoutStatus !== "string" ||
    typeof node.createdAt !== "string" ||
    typeof node.createdBy !== "string" ||
    typeof node.fundsTransferred !== "boolean" ||
    !(node.ledgerGroupId === null || typeof node.ledgerGroupId === "string")
  ) {
    return null;
  }
  return {
    id: node.id,
    organizationId: node.organizationId,
    receiptId: node.receiptId,
    stationId: node.stationId,
    transactionId: node.transactionId,
    amountLkr: node.amountLkr,
    currency: node.currency,
    status: node.status,
    reasonCode: node.reasonCode,
    providerPayoutStatus: node.providerPayoutStatus,
    ledgerGroupId: node.ledgerGroupId,
    createdAt: node.createdAt,
    createdBy: node.createdBy,
    fundsTransferred: node.fundsTransferred,
  };
}

/**
 * Loads PAY-06 refund gates from Station GraphQL.
 * Optional receipt probe via OPERATOR_REFUND_RECEIPT_ID.
 */
export async function getRefundSnapshot(
  organizationId: string | null | undefined,
): Promise<RefundSnapshot> {
  const endpoint = process.env.STATION_GRAPHQL_URL;
  const receiptId = resolveRefundReceiptId();
  if (!endpoint) {
    return {
      state: "unavailable",
      message: "Station API is not configured.",
      receiptId,
    };
  }
  if (!organizationId) {
    return {
      state: "unavailable",
      message: "Active organization is required to load refund status.",
      receiptId,
    };
  }

  try {
    const useReceipt = receiptId !== null;
    const response = await fetch(endpoint, {
      method: "POST",
      headers: {
        "Content-Type": "application/json",
        ...(await getAuthHeaders()),
      },
      body: JSON.stringify({
        query: useReceipt ? STATUS_WITH_RECEIPT_QUERY : STATUS_QUERY,
        variables: useReceipt
          ? { organizationId, receiptId }
          : { organizationId },
      }),
      cache: "no-store",
      redirect: "error",
      signal: AbortSignal.timeout(5000),
    });

    if (!response.ok) {
      return {
        state: "unavailable",
        message: "Refund status could not be loaded. Try again shortly.",
        receiptId,
      };
    }

    const payload = (await response.json()) as {
      data?: { refundProviderStatus?: unknown; refundRequests?: unknown };
      errors?: Array<{ message?: string }>;
    };

    if (Array.isArray(payload.errors) && payload.errors.length > 0) {
      return {
        state: "unavailable",
        message: "Refund status could not be loaded. Try again shortly.",
        receiptId,
      };
    }

    const status = parseRefundProviderStatus(payload.data?.refundProviderStatus);
    if (!status) {
      return {
        state: "unavailable",
        message: "Refund status could not be loaded. Try again shortly.",
        receiptId,
      };
    }

    const requests: RefundRequestLike[] = [];
    if (useReceipt) {
      if (!Array.isArray(payload.data?.refundRequests)) {
        return {
          state: "unavailable",
          message: "Refund requests could not be loaded. Try again shortly.",
          receiptId,
        };
      }
      for (const raw of payload.data.refundRequests) {
        const parsed = parseRefundRequest(raw);
        if (!parsed) {
          return {
            state: "unavailable",
            message: "Refund request payload was malformed.",
            receiptId,
          };
        }
        requests.push(parsed);
      }
    }

    return { state: "live", status, receiptId, requests };
  } catch {
    return {
      state: "unavailable",
      message: "Refund status could not be loaded. Try again shortly.",
      receiptId,
    };
  }
}
