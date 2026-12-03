import {
  formatSessionReceiptDownloadJson,
  formatSessionReceiptDownloadText,
  type SessionReceiptDownloadArtifact,
  type SessionReceiptDownloadSource,
} from "./session-receipt-download";

export type {
  SessionReceiptDownloadArtifact,
  SessionReceiptDownloadSource,
} from "./session-receipt-download";

export type SessionReceiptSnapshot =
  | { state: "found"; receipt: SessionReceiptDownloadSource }
  | { state: "missing"; detail: string }
  | { state: "unavailable"; detail: string };

const SESSION_RECEIPT_QUERY = `
  query SessionReceipt($organizationId: ID!, $receiptId: ID!) {
    sessionReceipt: driverSessionReceipt(organizationId: $organizationId, receiptId: $receiptId) {
      id
      organizationId
      receiptNumber
      receiptSequence
      stationId
      transactionId
      siteId
      evseId
      quoteId
      tariffVersionId
      currency
      timezone
      lifecycleStatus
      paymentStatus
      paymentIntentId
      billOutcome
      reviewReason
      subtotalLkr
      taxTotalLkr
      totalLkr
      energyKwh
      durationMinutes
      idleMinutes
      meterQuality
      issuedAt
      createdAt
      createdBy
      paidInvoiceClaim
      paymentCaptureEnabled
    }
  }
`;

/** Session-derived headers only — never STATION_GRAPHQL_AUTHORIZATION (AUD-NEW-002). */
function resolveAuthHeaders(explicit?: Record<string, string> | null): Record<string, string> {
  if (!explicit || Object.keys(explicit).length === 0) return {};
  return { ...explicit };
}

function parseReceipt(value: unknown): SessionReceiptDownloadSource | null {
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
    "meterQuality",
    "createdAt",
    "createdBy",
  ] as const;
  for (const key of requiredStrings) {
    if (typeof row[key] !== "string") return null;
  }
  if (typeof row.receiptSequence !== "number") return null;
  if (typeof row.subtotalLkr !== "number") return null;
  if (typeof row.taxTotalLkr !== "number") return null;
  if (typeof row.totalLkr !== "number") return null;
  if (typeof row.paidInvoiceClaim !== "boolean") return null;
  if (typeof row.paymentCaptureEnabled !== "boolean") return null;
  return {
    id: row.id as string,
    organizationId: row.organizationId as string,
    receiptNumber: row.receiptNumber as string,
    receiptSequence: row.receiptSequence,
    stationId: row.stationId as string,
    transactionId: row.transactionId as string,
    siteId: typeof row.siteId === "string" ? row.siteId : null,
    evseId: typeof row.evseId === "number" ? row.evseId : null,
    quoteId: typeof row.quoteId === "string" ? row.quoteId : null,
    tariffVersionId: row.tariffVersionId as string,
    currency: row.currency as string,
    timezone: row.timezone as string,
    lifecycleStatus: row.lifecycleStatus as string,
    paymentStatus: row.paymentStatus as string,
    paymentIntentId: typeof row.paymentIntentId === "string" ? row.paymentIntentId : null,
    billOutcome: row.billOutcome as string,
    reviewReason: typeof row.reviewReason === "string" ? row.reviewReason : null,
    subtotalLkr: row.subtotalLkr,
    taxTotalLkr: row.taxTotalLkr,
    totalLkr: row.totalLkr,
    energyKwh: typeof row.energyKwh === "number" ? row.energyKwh : null,
    durationMinutes: typeof row.durationMinutes === "number" ? row.durationMinutes : null,
    idleMinutes: typeof row.idleMinutes === "number" ? row.idleMinutes : null,
    meterQuality: row.meterQuality as string,
    issuedAt: typeof row.issuedAt === "string" ? row.issuedAt : null,
    createdAt: row.createdAt as string,
    createdBy: row.createdBy as string,
    paidInvoiceClaim: row.paidInvoiceClaim,
    paymentCaptureEnabled: row.paymentCaptureEnabled,
  };
}

/** Authenticated PAY-05 sessionReceipt fetch (Station GraphQL). */
export async function getSessionReceipt(
  organizationId: string | null | undefined,
  receiptId: string | null | undefined,
  authHeaders?: Record<string, string> | null,
): Promise<SessionReceiptSnapshot> {
  const org = typeof organizationId === "string" ? organizationId.trim() : "";
  const id = typeof receiptId === "string" ? receiptId.trim() : "";
  if (!org || !id) {
    return {
      state: "missing",
      detail: "organizationId and receiptId are required",
    };
  }
  const endpoint =
    typeof process !== "undefined" && process.env?.STATION_GRAPHQL_URL
      ? process.env.STATION_GRAPHQL_URL.trim()
      : "";
  if (!endpoint) {
    return { state: "unavailable", detail: "Station API is not configured." };
  }
  try {
    const response = await fetch(endpoint, {
      method: "POST",
      headers: {
        "Content-Type": "application/json",
        ...resolveAuthHeaders(authHeaders),
      },
      body: JSON.stringify({
        query: SESSION_RECEIPT_QUERY,
        variables: { organizationId: org, receiptId: id },
      }),
      cache: "no-store",
      redirect: "error",
      signal: AbortSignal.timeout(8000),
    });
    if (!response.ok) {
      return { state: "unavailable", detail: `Station GraphQL HTTP ${response.status}` };
    }
    const payload = (await response.json()) as {
      data?: { sessionReceipt?: unknown };
      errors?: Array<{ message?: string }>;
    };
    if (payload.errors?.length) {
      return {
        state: "unavailable",
        detail: "Receipt could not be loaded.",
      };
    }
    if (!payload.data || !Object.hasOwn(payload.data, "sessionReceipt")) {
      return {
        state: "unavailable",
        detail: "Receipt could not be loaded.",
      };
    }
    if (payload.data.sessionReceipt === null) {
      return { state: "missing", detail: "Receipt not found for tenant" };
    }
    const receipt = parseReceipt(payload.data.sessionReceipt);
    if (!receipt || receipt.organizationId !== org || receipt.id !== id) {
      return { state: "unavailable", detail: "Invalid sessionReceipt payload" };
    }
    return { state: "found", receipt };
  } catch {
    return {
      state: "unavailable",
      detail: "Station API could not be reached.",
    };
  }
}

export async function downloadSessionReceiptJson(
  organizationId: string,
  receiptId: string,
  authHeaders?: Record<string, string> | null,
): Promise<
  | { state: "ready"; artifact: SessionReceiptDownloadArtifact }
  | { state: "unavailable"; detail: string }
> {
  const snapshot = await getSessionReceipt(organizationId, receiptId, authHeaders);
  if (snapshot.state !== "found") {
    return { state: "unavailable", detail: snapshot.detail };
  }
  try {
    return {
      state: "ready",
      artifact: formatSessionReceiptDownloadJson(snapshot.receipt),
    };
  } catch (error) {
    return {
      state: "unavailable",
      detail: error instanceof Error ? error.message : "Receipt download refused",
    };
  }
}

export async function downloadSessionReceiptText(
  organizationId: string,
  receiptId: string,
  authHeaders?: Record<string, string> | null,
): Promise<
  | { state: "ready"; artifact: SessionReceiptDownloadArtifact }
  | { state: "unavailable"; detail: string }
> {
  const snapshot = await getSessionReceipt(organizationId, receiptId, authHeaders);
  if (snapshot.state !== "found") {
    return { state: "unavailable", detail: snapshot.detail };
  }
  try {
    return {
      state: "ready",
      artifact: formatSessionReceiptDownloadText(snapshot.receipt),
    };
  } catch (error) {
    return {
      state: "unavailable",
      detail: error instanceof Error ? error.message : "Receipt download refused",
    };
  }
}
