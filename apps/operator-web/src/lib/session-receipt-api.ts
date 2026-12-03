import { getAuthHeaders } from "./auth";
import {
  interpretSessionReceiptGate,
  type SessionReceiptLike,
} from "./session-receipt-policy";

export type OperatorSessionReceipt = SessionReceiptLike & {
  id: string;
  organizationId: string;
  receiptNumber: string;
  receiptSequence: number;
  stationId: string;
  transactionId: string;
  tariffVersionId: string;
  timezone: string;
  lifecycleStatus: string;
  billOutcome: string;
  subtotalLkr: number;
  taxTotalLkr: number;
  totalLkr: number;
  createdAt: string;
  createdBy: string;
  energyKwh: number | null;
  durationMinutes: number | null;
};

export type SessionReceiptSnapshot =
  | { state: "found"; receipt: OperatorSessionReceipt }
  | { state: "missing"; message: string }
  | { state: "unavailable"; message: string };

const SESSION_RECEIPT_QUERY = `
  query OperatorSessionReceipt($organizationId: ID!, $receiptId: ID!) {
    sessionReceipt(organizationId: $organizationId, receiptId: $receiptId) {
      id
      organizationId
      receiptNumber
      receiptSequence
      stationId
      transactionId
      tariffVersionId
      currency
      timezone
      lifecycleStatus
      paymentStatus
      billOutcome
      subtotalLkr
      taxTotalLkr
      totalLkr
      energyKwh
      durationMinutes
      createdAt
      createdBy
      paidInvoiceClaim
      paymentCaptureEnabled
    }
  }
`;

export function parseOperatorSessionReceipt(
  value: unknown,
): OperatorSessionReceipt | null {
  if (value === null || typeof value !== "object" || Array.isArray(value)) {
    return null;
  }
  const row = value as Record<string, unknown>;
  const requiredStrings = [
    "id",
    "organizationId",
    "receiptNumber",
    "stationId",
    "transactionId",
    "tariffVersionId",
    "currency",
    "timezone",
    "lifecycleStatus",
    "paymentStatus",
    "billOutcome",
    "createdAt",
    "createdBy",
  ] as const;
  for (const key of requiredStrings) {
    if (typeof row[key] !== "string") return null;
  }
  if (
    typeof row.receiptSequence !== "number" ||
    typeof row.subtotalLkr !== "number" ||
    typeof row.taxTotalLkr !== "number" ||
    typeof row.totalLkr !== "number" ||
    typeof row.paidInvoiceClaim !== "boolean" ||
    typeof row.paymentCaptureEnabled !== "boolean"
  ) {
    return null;
  }
  return {
    id: row.id as string,
    organizationId: row.organizationId as string,
    receiptNumber: row.receiptNumber as string,
    receiptSequence: row.receiptSequence,
    stationId: row.stationId as string,
    transactionId: row.transactionId as string,
    tariffVersionId: row.tariffVersionId as string,
    currency: row.currency as string,
    timezone: row.timezone as string,
    lifecycleStatus: row.lifecycleStatus as string,
    paymentStatus: row.paymentStatus as string,
    billOutcome: row.billOutcome as string,
    subtotalLkr: row.subtotalLkr,
    taxTotalLkr: row.taxTotalLkr,
    totalLkr: row.totalLkr,
    energyKwh: typeof row.energyKwh === "number" ? row.energyKwh : null,
    durationMinutes:
      typeof row.durationMinutes === "number" ? row.durationMinutes : null,
    createdAt: row.createdAt as string,
    createdBy: row.createdBy as string,
    paidInvoiceClaim: row.paidInvoiceClaim,
    paymentCaptureEnabled: row.paymentCaptureEnabled,
  };
}

/**
 * Loads PAY-05 `sessionReceipt` for operator chrome.
 * Missing ids stay missing; capture stays fail-closed in presentation.
 */
export async function getOperatorSessionReceipt(args: {
  organizationId: string | null | undefined;
  receiptId: string | null | undefined;
}): Promise<SessionReceiptSnapshot> {
  const organizationId =
    typeof args.organizationId === "string" ? args.organizationId.trim() : "";
  const receiptId =
    typeof args.receiptId === "string" ? args.receiptId.trim() : "";
  if (!organizationId || !receiptId) {
    return {
      state: "missing",
      message: "Organization and receiptId are required to load a session receipt.",
    };
  }

  const endpoint = process.env.STATION_GRAPHQL_URL;
  if (!endpoint) {
    return { state: "unavailable", message: "Station API is not configured." };
  }

  try {
    const response = await fetch(endpoint, {
      method: "POST",
      headers: {
        "Content-Type": "application/json",
        ...(await getAuthHeaders()),
      },
      body: JSON.stringify({
        query: SESSION_RECEIPT_QUERY,
        variables: { organizationId, receiptId },
      }),
      cache: "no-store",
      redirect: "error",
      signal: AbortSignal.timeout(5000),
    });

    if (!response.ok) {
      return {
        state: "unavailable",
        message: `Station API returned HTTP ${response.status}.`,
      };
    }

    const payload = (await response.json()) as {
      data?: { sessionReceipt?: unknown };
      errors?: Array<{ message?: string }>;
    };

    if (Array.isArray(payload.errors) && payload.errors.length > 0) {
      const msg = payload.errors[0]?.message ?? "";
      if (/not found|missing/i.test(msg)) {
        return { state: "missing", message: "Session receipt was not found." };
      }
      return {
        state: "unavailable",
        message: "Session receipt could not be loaded.",
      };
    }

    if (payload.data?.sessionReceipt === null) {
      return { state: "missing", message: "Session receipt was not found." };
    }
    const parsed = parseOperatorSessionReceipt(payload.data?.sessionReceipt);
    if (!parsed || parsed.id !== receiptId || parsed.organizationId !== organizationId) {
      return { state: "unavailable", message: "Session receipt response was invalid." };
    }

    // Force fail-closed fields into the stored receipt for downstream UI.
    const gate = interpretSessionReceiptGate(parsed);
    return {
      state: "found",
      receipt: {
        ...parsed,
        paymentCaptureEnabled: gate.paymentCaptureEnabled,
        paidInvoiceClaim: gate.paidInvoiceClaim,
      },
    };
  } catch {
    return {
      state: "unavailable",
      message: "Session receipt could not be loaded.",
    };
  }
}
