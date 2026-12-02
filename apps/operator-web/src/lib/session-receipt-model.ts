import type { OperatorSessionReceipt, SessionReceiptSnapshot } from "./session-receipt-api";
import {
  interpretSessionReceiptGate,
  type SessionReceiptGateInterpretation,
} from "./session-receipt-policy";

export type SessionReceiptAvailability =
  | "found"
  | "missing"
  | "unavailable"
  | "needs-receipt-id";

export type SessionReceiptPresentationModel = {
  availability: SessionReceiptAvailability;
  errorMessage: string | null;
  gate: SessionReceiptGateInterpretation;
  receipt: OperatorSessionReceipt | null;
  matchesSession: boolean;
};

/**
 * Builds PAY-05 operator receipt presentation without inventing paid invoices.
 */
export function buildSessionReceiptModel(args: {
  snapshot: SessionReceiptSnapshot | null;
  expectedTransactionId: string;
  receiptIdParam: string | null;
}): SessionReceiptPresentationModel {
  if (!args.receiptIdParam) {
    return {
      availability: "needs-receipt-id",
      errorMessage: null,
      gate: interpretSessionReceiptGate(null),
      receipt: null,
      matchesSession: false,
    };
  }

  if (!args.snapshot) {
    return {
      availability: "unavailable",
      errorMessage: "Session receipt could not be loaded.",
      gate: interpretSessionReceiptGate(null),
      receipt: null,
      matchesSession: false,
    };
  }

  if (args.snapshot.state !== "found") {
    return {
      availability: args.snapshot.state,
      errorMessage: args.snapshot.message,
      gate: interpretSessionReceiptGate(null),
      receipt: null,
      matchesSession: false,
    };
  }

  const gate = interpretSessionReceiptGate(args.snapshot.receipt);
  return {
    availability: "found",
    errorMessage: null,
    gate,
    receipt: args.snapshot.receipt,
    matchesSession:
      args.snapshot.receipt.transactionId === args.expectedTransactionId,
  };
}
