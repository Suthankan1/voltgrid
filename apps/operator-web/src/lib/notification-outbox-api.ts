import { getAuthHeaders } from "./auth";
import { isCollectionCursor, readPageInfo, type PageInfo } from "./collection-pagination";
import {
  interpretNotificationProviderStatus,
  normalizeNotificationOutboxEntry,
  validNotificationOutboxEntry,
  validNotificationProviderStatus,
  type NotificationOutboxEntryPayload,
  type NotificationProviderStatusPayload,
} from "./notification-outbox-policy";

export type {
  NotificationOutboxEntryPayload,
  NotificationProviderStatusPayload,
} from "./notification-outbox-policy";
export {
  DISABLED_NOTIFICATION_PROVIDER_STATUS,
  interpretNotificationProviderStatus,
  normalizeNotificationOutboxEntry,
  validNotificationOutboxEntry,
  validNotificationProviderStatus,
} from "./notification-outbox-policy";

const PROVIDER = `
  notificationProviderStatus(organizationId: $organizationId) {
    paidProviderMode paidProviderEnabled remoteDeliveryClaimAllowed
  }
`;
const ENTRY_FIELDS = `
  id organizationId recipientSubjectId channel eventType locale templateKey
  payloadRedacted status attemptCount lastError createdAt updatedAt remoteDeliveryClaimed paidProviderMode
`;
const OUTBOX_QUERY = `
  query OperatorNotificationOutbox($organizationId: String!, $after: String) {
    ${PROVIDER}
    notificationOutboxConnection(organizationId: $organizationId, first: 20, after: $after) {
      nodes { ${ENTRY_FIELDS} }
      pageInfo { hasNextPage endCursor }
    }
  }
`;
const LEGACY_QUERY = `
  query OperatorNotificationOutboxLegacy($organizationId: String!) {
    ${PROVIDER}
    notificationOutbox(organizationId: $organizationId) { ${ENTRY_FIELDS} }
  }
`;

type OutboxResponse = {
  data?: {
    notificationProviderStatus?: unknown;
    notificationOutbox?: unknown;
    notificationOutboxConnection?: { nodes?: unknown; pageInfo?: PageInfo };
  };
  errors?: { message?: string; extensions?: { code?: string; classification?: string } }[];
};

export type NotificationOutboxSnapshot =
  | {
      state: "live";
      nextCursor: string | null;
      limited: boolean;
      organizationId: string;
      provider: NotificationProviderStatusPayload;
      providerDetail: string;
      entries: NotificationOutboxEntryPayload[];
    }
  | {
      state: "unavailable" | "missing";
      organizationId: string;
      provider: NotificationProviderStatusPayload;
      providerDetail: string;
      message: string;
      entries: NotificationOutboxEntryPayload[];
    };

export async function getNotificationOutboxSnapshot(
  organizationId: string | null | undefined,
  after?: string | string[],
): Promise<NotificationOutboxSnapshot> {
  const org = typeof organizationId === "string" ? organizationId.trim() : "";
  const withheld = interpretNotificationProviderStatus(null);
  function unavailable(message: string, state: "missing" | "unavailable" = "unavailable"): NotificationOutboxSnapshot {
    return {
      state, organizationId: org, provider: withheld.status,
      providerDetail: withheld.detail, message, entries: [],
    };
  }

  if (!org) return unavailable("Organization context is required to load notification outbox.", "missing");
  const endpoint = process.env.OPERATIONS_GRAPHQL_URL;
  if (!endpoint) return unavailable("Operations API is not configured.");
  const invalidPage = "This outbox page link is no longer valid. Return to the first page.";
  if (after !== undefined && !isCollectionCursor(after)) return unavailable(invalidPage);

  try {
    const headers = { "Content-Type": "application/json", ...(await getAuthHeaders()) };
    const request = async (query: string, variables: Record<string, string | null>): Promise<OutboxResponse> => {
      const response = await fetch(endpoint, {
        method: "POST",
        headers,
        body: JSON.stringify({ query, variables }),
        cache: "no-store",
        redirect: "error",
        signal: AbortSignal.timeout(5000),
      });
      if (!response.ok) throw new Error("Outbox query unavailable");
      return response.json();
    };

    let payload = await request(OUTBOX_QUERY, { organizationId: org, after: after ?? null });
    let limited = false;
    if (payload.errors?.length) {
      const pagingUnavailable = payload.errors.every(error =>
        error.extensions?.code === "NOTIFICATION_OUTBOX_CURSOR_UNCONFIGURED" ||
        (error.extensions?.classification === "ValidationError" &&
          error.message?.includes("FieldUndefined@[notificationOutboxConnection]"))
      );
      if (pagingUnavailable && after === undefined) {
        payload = await request(LEGACY_QUERY, { organizationId: org });
        limited = true;
      } else if (pagingUnavailable) {
        return unavailable("Outbox pagination is unavailable. Return to the first page for recent entries.");
      } else if (after && payload.errors.every(error =>
        error.extensions?.code === "BAD_REQUEST" && error.message === "Invalid notification outbox cursor"
      )) {
        return unavailable(invalidPage);
      }
    }

    if (payload.errors?.length) return unavailable("Notification outbox could not be loaded.");
    const provider = payload.data?.notificationProviderStatus;
    const interpreted = validNotificationProviderStatus(provider) ? interpretNotificationProviderStatus(provider) : withheld;
    const connection = payload.data?.notificationOutboxConnection;
    const rows = limited ? payload.data?.notificationOutbox : connection?.nodes;
    const invalidResponse = "Notification outbox response failed validation.";
    if (!Array.isArray(rows) || rows.length > (limited ? 50 : 20)) return unavailable(invalidResponse);
    const page = limited ? { nextCursor: null } : readPageInfo(connection?.pageInfo, rows.length, after);
    if (!page) return unavailable(invalidResponse);

    const entries: NotificationOutboxEntryPayload[] = [];
    for (const row of rows) {
      if (!validNotificationOutboxEntry(row) || row.organizationId !== org) return unavailable(invalidResponse);
      entries.push(normalizeNotificationOutboxEntry(row));
    }
    return {
      state: "live",
      organizationId: org,
      provider: interpreted.status,
      providerDetail: interpreted.detail,
      entries,
      nextCursor: page.nextCursor,
      limited,
    };
  } catch {
    return unavailable("Notification outbox could not be loaded. Try again shortly.");
  }
}
