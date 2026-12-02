import type { RefundSnapshot } from "./refund-api";
import {
  interpretRefundProviderStatus,
  normalizeRefundRequest,
  type RefundGateInterpretation,
  type RefundRequestLike,
} from "./refund-policy";

export type RefundAvailability = "live" | "unavailable" | "empty";

export type RefundRequestPresentation = {
  id: string;
  receiptId: string;
  stationId: string;
  transactionId: string;
  amountLabel: string;
  status: string;
  reasonCode: string;
  providerPayoutStatus: string;
  fundsTransferredHonest: boolean;
  fundsTransferredClaim: boolean;
  createdAt: string;
};

export type RefundPresentationModel = {
  availability: RefundAvailability;
  errorMessage: string | null;
  gate: RefundGateInterpretation;
  receiptId: string | null;
  requestCount: number | null;
  items: RefundRequestPresentation[];
};

function toItem(row: RefundRequestLike): RefundRequestPresentation {
  const normalized = normalizeRefundRequest(row);
  return {
    id: normalized.id,
    receiptId: normalized.receiptId,
    stationId: normalized.stationId,
    transactionId: normalized.transactionId,
    amountLabel: `${normalized.amountLkr} ${normalized.currency}`,
    status: normalized.status,
    reasonCode: normalized.reasonCode,
    providerPayoutStatus: normalized.providerPayoutStatus,
    fundsTransferredHonest: normalized.fundsTransferred,
    fundsTransferredClaim: row.fundsTransferred,
    createdAt: normalized.createdAt,
  };
}

/**
 * Builds PAY-06 presentation without enabling provider payout.
 */
export function buildRefundModel(snapshot: RefundSnapshot): RefundPresentationModel {
  if (snapshot.state === "unavailable") {
    return {
      availability: "unavailable",
      errorMessage: snapshot.message,
      gate: interpretRefundProviderStatus(null),
      receiptId: snapshot.receiptId,
      requestCount: null,
      items: [],
    };
  }

  const gate = interpretRefundProviderStatus(snapshot.status);
  if (snapshot.receiptId && snapshot.requests.length === 0) {
    return {
      availability: "empty",
      errorMessage: null,
      gate,
      receiptId: snapshot.receiptId,
      requestCount: 0,
      items: [],
    };
  }

  return {
    availability: "live",
    errorMessage: null,
    gate,
    receiptId: snapshot.receiptId,
    requestCount: snapshot.receiptId ? snapshot.requests.length : null,
    items: snapshot.requests.map(toItem),
  };
}
