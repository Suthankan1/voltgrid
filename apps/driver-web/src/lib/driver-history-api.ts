import {
  interpretDriverHistoryPage,
  type DriverHistoryPageLike,
} from "./driver-history-policy";

export type DriverHistoryReceipt = {
  missingReceipt: boolean;
  receiptId: string | null;
  receiptNumber: string | null;
  lifecycleStatus: string | null;
  paymentStatus: string | null;
  totalLkr: number | null;
  paidInvoiceClaim: boolean;
};

export type DriverHistoryItem = {
  organizationId: string;
  stationId: string;
  transactionId: string;
  evseId: number;
  lifecycleStatus: string;
  completenessStatus: string;
  startedAt: string | null;
  endedAt: string | null;
  linkedAt: string;
  receipt: DriverHistoryReceipt;
  supportReference: string;
  exportAllowed: boolean;
};

export type DriverHistorySnapshot =
  | {
      state: "live";
      page: number;
      size: number;
      totalElements: number;
      totalPages: number;
      hasNext: boolean;
      exportMode: string;
      items: DriverHistoryItem[];
      interpretation: ReturnType<typeof interpretDriverHistoryPage>;
    }
  | {
      state: "unavailable";
      message: string;
      interpretation: ReturnType<typeof interpretDriverHistoryPage>;
    };

const HISTORY_QUERY = `
  query DriverChargingHistory($organizationId: ID, $page: Int, $size: Int) {
    driverChargingHistory(organizationId: $organizationId, page: $page, size: $size) {
      content {
        organizationId
        stationId
        transactionId
        evseId
        lifecycleStatus
        completenessStatus
        startedAt
        endedAt
        linkedAt
        receipt {
          missingReceipt
          receiptId
          receiptNumber
          lifecycleStatus
          paymentStatus
          totalLkr
          paidInvoiceClaim
        }
        supportReference
        exportAllowed
      }
      page
      size
      totalElements
      totalPages
      hasNext
      exportMode
    }
  }
`;

function authHeaders(): Record<string, string> {
  const token =
    typeof process !== "undefined" && process.env?.STATION_GRAPHQL_AUTHORIZATION
      ? process.env.STATION_GRAPHQL_AUTHORIZATION.trim()
      : "";
  if (!token) return {};
  return { Authorization: token.startsWith("Bearer ") ? token : `Bearer ${token}` };
}

function parseReceipt(value: unknown): DriverHistoryReceipt | null {
  if (value === null || typeof value !== "object" || Array.isArray(value)) return null;
  const node = value as Record<string, unknown>;
  if (
    typeof node.missingReceipt !== "boolean" ||
    typeof node.paidInvoiceClaim !== "boolean" ||
    !(node.receiptId === null || typeof node.receiptId === "string") ||
    !(node.receiptNumber === null || typeof node.receiptNumber === "string") ||
    !(node.lifecycleStatus === null || typeof node.lifecycleStatus === "string") ||
    !(node.paymentStatus === null || typeof node.paymentStatus === "string") ||
    !(node.totalLkr === null || typeof node.totalLkr === "number")
  ) {
    return null;
  }
  return {
    missingReceipt: node.missingReceipt,
    receiptId: node.receiptId,
    receiptNumber: node.receiptNumber,
    lifecycleStatus: node.lifecycleStatus,
    paymentStatus: node.paymentStatus,
    totalLkr: node.totalLkr,
    paidInvoiceClaim: node.paidInvoiceClaim,
  };
}

function parseItem(value: unknown): DriverHistoryItem | null {
  if (value === null || typeof value !== "object" || Array.isArray(value)) return null;
  const node = value as Record<string, unknown>;
  const receipt = parseReceipt(node.receipt);
  if (
    !receipt ||
    typeof node.organizationId !== "string" ||
    typeof node.stationId !== "string" ||
    typeof node.transactionId !== "string" ||
    typeof node.evseId !== "number" ||
    typeof node.lifecycleStatus !== "string" ||
    typeof node.completenessStatus !== "string" ||
    typeof node.linkedAt !== "string" ||
    typeof node.supportReference !== "string" ||
    typeof node.exportAllowed !== "boolean" ||
    !(node.startedAt === null || typeof node.startedAt === "string") ||
    !(node.endedAt === null || typeof node.endedAt === "string")
  ) {
    return null;
  }
  return {
    organizationId: node.organizationId,
    stationId: node.stationId,
    transactionId: node.transactionId,
    evseId: node.evseId,
    lifecycleStatus: node.lifecycleStatus,
    completenessStatus: node.completenessStatus,
    startedAt: node.startedAt,
    endedAt: node.endedAt,
    linkedAt: node.linkedAt,
    receipt,
    supportReference: node.supportReference,
    exportAllowed: node.exportAllowed,
  };
}

/**
 * DRV-06 history fetch. Export stays DISABLED; missing receipts stay missing.
 */
export async function getDriverChargingHistory(input?: {
  organizationId?: string | null;
  page?: number;
  size?: number;
  authHeaders?: Record<string, string>;
}): Promise<DriverHistorySnapshot> {
  const endpoint =
    typeof process !== "undefined" && process.env?.STATION_GRAPHQL_URL
      ? process.env.STATION_GRAPHQL_URL.trim()
      : "";
  if (!endpoint) {
    return {
      state: "unavailable",
      message: "Station API is not configured.",
      interpretation: interpretDriverHistoryPage(null),
    };
  }

  try {
    const response = await fetch(endpoint, {
      method: "POST",
      headers: {
        "Content-Type": "application/json",
        ...(input?.authHeaders && Object.keys(input.authHeaders).length > 0
          ? input.authHeaders
          : authHeaders()),
      },
      body: JSON.stringify({
        query: HISTORY_QUERY,
        variables: {
          organizationId: input?.organizationId ?? null,
          page: input?.page ?? 0,
          size: input?.size ?? 20,
        },
      }),
      cache: "no-store",
      signal: AbortSignal.timeout(5000),
    });

    if (!response.ok) {
      return {
        state: "unavailable",
        message: `Station API returned HTTP ${response.status}.`,
        interpretation: interpretDriverHistoryPage(null),
      };
    }

    const payload = (await response.json()) as {
      data?: { driverChargingHistory?: unknown };
      errors?: Array<{ message?: string }>;
    };

    if (payload.errors?.length || !payload.data?.driverChargingHistory) {
      return {
        state: "unavailable",
        message: "Charging history could not be loaded.",
        interpretation: interpretDriverHistoryPage(null),
      };
    }

    const pageNode = payload.data.driverChargingHistory as Record<string, unknown>;
    if (
      !Array.isArray(pageNode.content) ||
      typeof pageNode.page !== "number" ||
      typeof pageNode.size !== "number" ||
      typeof pageNode.totalElements !== "number" ||
      typeof pageNode.totalPages !== "number" ||
      typeof pageNode.hasNext !== "boolean" ||
      typeof pageNode.exportMode !== "string"
    ) {
      return {
        state: "unavailable",
        message: "Charging history could not be loaded.",
        interpretation: interpretDriverHistoryPage(null),
      };
    }

    const items: DriverHistoryItem[] = [];
    for (const raw of pageNode.content) {
      const parsed = parseItem(raw);
      if (!parsed) {
        return {
          state: "unavailable",
          message: "Charging history could not be loaded.",
          interpretation: interpretDriverHistoryPage(null),
        };
      }
      items.push(parsed);
    }

    const pageLike: DriverHistoryPageLike = {
      exportMode: pageNode.exportMode,
      content: items.map((item) => ({
        receipt: {
          missingReceipt: item.receipt.missingReceipt,
          paymentStatus: item.receipt.paymentStatus,
          paidInvoiceClaim: item.receipt.paidInvoiceClaim,
        },
      })),
    };

    return {
      state: "live",
      page: pageNode.page,
      size: pageNode.size,
      totalElements: pageNode.totalElements,
      totalPages: pageNode.totalPages,
      hasNext: pageNode.hasNext,
      exportMode: pageNode.exportMode,
      items,
      interpretation: interpretDriverHistoryPage(pageLike),
    };
  } catch {
    return {
      state: "unavailable",
      message: "Station API could not be reached for charging history.",
      interpretation: interpretDriverHistoryPage(null),
    };
  }
}
